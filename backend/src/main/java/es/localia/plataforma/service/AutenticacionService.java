package es.localia.plataforma.service;

import es.localia.plataforma.dto.AdminSesionDtos.*;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.entity.Administrador;
import es.localia.plataforma.entity.SesionAdministrador;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.repository.AdministradorRepository;
import es.localia.plataforma.repository.SesionAdministradorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Service
public class AutenticacionService {
    static final Duration DURACION_MAXIMA = Duration.ofHours(12);
    static final Duration INACTIVIDAD_MAXIMA = Duration.ofHours(2);
    // Bloqueo por (cuenta, cliente): un tercero solo bloquea su propio origen, no al administrador legítimo (hallazgo M3).
    static final int MAXIMO_INTENTOS = 5;
    // Con 50 fallos de la cuenta en 15 min se considera «bajo ataque»: cada origen pasa a tener un único intento, pero un origen
    // sin fallos recientes (el administrador) sigue pudiendo entrar. Nunca se bloquea la cuenta entera.
    static final int MAXIMO_INTENTOS_CUENTA = 50;
    static final Duration BLOQUEO = Duration.ofMinutes(15);
    static final int MAXIMO_PARES = 10_000;
    private static final Duration REFRESCO_ACTIVIDAD = Duration.ofSeconds(60);
    private static final String MENSAJE_CREDENCIALES = "Usuario o contraseña incorrectos, o acceso bloqueado temporalmente";
    private static final Logger log = LoggerFactory.getLogger(AutenticacionService.class);

    private final AdministradorRepository administradores;
    private final SesionAdministradorRepository sesiones;
    private final AuditoriaService auditoria;
    private final Clock reloj;
    private final BCryptPasswordEncoder cifrado = new BCryptPasswordEncoder(12);
    // Hash de referencia para igualar el tiempo de respuesta cuando el usuario no existe.
    private final String hashReferencia = cifrado.encode(TokenSeguro.generar());
    // Intentos recientes por huella de (cuenta, cliente) y por cuenta («cuenta|id»), solo en memoria; nunca la IP en claro.
    private record Intentos(Instant desde, int cuenta, Instant bloqueadoHasta) {
        // Caduca al terminar su bloqueo o, sin bloqueo, al terminar su ventana de 15 minutos.
        boolean caducado(Instant ahora) {
            return bloqueadoHasta != null ? !bloqueadoHasta.isAfter(ahora) : !desde.plus(BLOQUEO).isAfter(ahora);
        }
        int vigente(Instant ahora) { return caducado(ahora) ? 0 : cuenta; }
    }
    private static final Intentos SIN_FALLOS = new Intentos(Instant.EPOCH, 0, null);
    private final java.util.concurrent.ConcurrentHashMap<String, Intentos> intentos = new java.util.concurrent.ConcurrentHashMap<>();

    public AutenticacionService(AdministradorRepository administradores, SesionAdministradorRepository sesiones,
                                AuditoriaService auditoria, Clock reloj) {
        this.administradores = administradores;
        this.sesiones = sesiones;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    // Comprueba credenciales con bloqueo por intentos y crea una sesión opaca. El intento se reserva antes de comprobar la
    // contraseña (BCrypt tarda), para que una ráfaga en paralelo desde un origen no supere su cupo.
    // «cliente» es la clave del visitante que calcula LimiteSolicitudesFilter (IP verificada por el frontend o IP del par TCP).
    @Transactional(noRollbackFor = ErrorNegocio.class)
    public SesionIniciadaDto iniciarSesion(String usuario, String contrasena, String cliente) {
        Instant ahora = reloj.instant();
        Administrador admin = administradores.findByUsuario(usuario.strip().toLowerCase(Locale.ROOT)).orElse(null);
        if (admin == null || !admin.isActivo()) {
            cifrado.matches(contrasena, hashReferencia);
            throw credencialesInvalidas();
        }
        String par = TokenSeguro.huella(admin.getId() + "|" + (cliente == null ? "desconocido" : cliente));
        boolean bajoAtaque = intentos.getOrDefault("cuenta|" + admin.getId(), SIN_FALLOS).vigente(ahora) >= MAXIMO_INTENTOS_CUENTA;
        if (!reservarIntento(admin, par, bajoAtaque ? 1 : MAXIMO_INTENTOS, ahora)) {
            cifrado.matches(contrasena, hashReferencia);
            log.warn("operacion=iniciar_sesion resultado=bloqueado bajo_ataque={} administrador_id={}", bajoAtaque, admin.getId());
            throw credencialesInvalidas();
        }
        if (!cifrado.matches(contrasena, admin.getHashContrasena())) {
            registrarFallo(admin, ahora);
            throw credencialesInvalidas();
        }
        intentos.remove(par);
        admin.setIntentosFallidos(0);
        admin.setBloqueadoHasta(null);
        admin.setUltimoAcceso(ahora);
        String token = TokenSeguro.generar();
        Instant expira = ahora.plus(DURACION_MAXIMA);
        sesiones.save(new SesionAdministrador(admin, TokenSeguro.huella(token), ahora, expira));
        auditoria.registrarComo(admin.getId(), admin.getUsuario(), "INICIAR_SESION", "SESION", null, null);
        log.info("operacion=iniciar_sesion resultado=ok administrador_id={}", admin.getId());
        return new SesionIniciadaDto(token, expira, convertir(admin));
    }

    // Reserva de forma atómica un intento del par (cuenta, cliente) en su ventana de 15 min. Al agotar el cupo, el par queda
    // bloqueado 15 min desde ese momento. Devuelve false si no quedan intentos. Un acceso correcto borra la reserva.
    private boolean reservarIntento(Administrador admin, String par, int limite, Instant ahora) {
        if (intentos.size() >= MAXIMO_PARES) intentos.entrySet().removeIf(e -> e.getValue().caducado(ahora));
        if (!intentos.containsKey(par) && intentos.size() >= MAXIMO_PARES) return true; // memoria llena: queda el limitador de peticiones
        boolean[] admitido = {false}, recienBloqueado = {false};
        intentos.compute(par, (k, v) -> {
            Intentos base = v == null || v.caducado(ahora) ? new Intentos(ahora, 0, null) : v;
            if (base.bloqueadoHasta() != null) return base;
            if (base.cuenta() >= limite) {
                recienBloqueado[0] = true;
                return new Intentos(base.desde(), base.cuenta(), ahora.plus(BLOQUEO));
            }
            admitido[0] = true;
            return new Intentos(base.desde(), base.cuenta() + 1, null);
        });
        if (recienBloqueado[0]) {
            auditoria.registrarComo(admin.getId(), admin.getUsuario(), "BLOQUEAR_ACCESO", "SESION", null, "Bloqueo temporal de un origen por intentos fallidos");
        }
        return admitido[0];
    }

    // Suma el fallo al contador de la cuenta en ventana de 15 min (solo en memoria) y al contador histórico en base de datos,
    // que es informativo (se pone a cero con un acceso correcto) y ya no bloquea la cuenta.
    private void registrarFallo(Administrador admin, Instant ahora) {
        Intentos cuenta = intentos.compute("cuenta|" + admin.getId(), (k, v) ->
                v == null || v.caducado(ahora) ? new Intentos(ahora, 1, null) : new Intentos(v.desde(), v.cuenta() + 1, null));
        admin.setIntentosFallidos(admin.getIntentosFallidos() + 1);
        log.warn("operacion=iniciar_sesion resultado=fallo administrador_id={} fallos_cuenta_15min={}", admin.getId(), cuenta.cuenta());
    }

    // Resuelve un token a su administrador si la sesión no ha caducado; refresca la actividad como mucho una vez por minuto.
    @Transactional
    public Optional<AdministradorAutenticado> validarSesion(String token) {
        Instant ahora = reloj.instant();
        String hash = TokenSeguro.huella(token);
        Optional<SesionAdministrador> encontrada = sesiones.findByHashToken(hash);
        if (encontrada.isEmpty()) return Optional.empty();
        SesionAdministrador sesion = encontrada.get();
        Administrador admin = sesion.getAdministrador();
        boolean caducada = !sesion.getExpiraEn().isAfter(ahora) || sesion.getUltimaActividad().plus(INACTIVIDAD_MAXIMA).isBefore(ahora);
        if (caducada || !admin.isActivo()) {
            sesiones.delete(sesion);
            return Optional.empty();
        }
        if (sesion.getUltimaActividad().plus(REFRESCO_ACTIVIDAD).isBefore(ahora)) sesion.setUltimaActividad(ahora);
        return Optional.of(new AdministradorAutenticado(admin.getId(), admin.getUsuario(), admin.getNombreVisible(), admin.isDebeCambiarContrasena(), hash));
    }

    // Cierra la sesión actual de forma explícita.
    @Transactional
    public void cerrarSesion(AdministradorAutenticado admin) {
        sesiones.borrarPorHash(admin.hashSesion());
        auditoria.registrar(admin, "CERRAR_SESION", "SESION", null, null);
    }

    // Devuelve los datos visibles de la cuenta autenticada.
    @Transactional(readOnly = true)
    public AdministradorDto obtenerCuenta(AdministradorAutenticado admin) {
        return convertir(administradores.findById(admin.id()).orElseThrow(() -> ErrorNegocio.noEncontrado("Cuenta no encontrada")));
    }

    // Cambia la contraseña verificando la actual, exige una política mínima y cierra las demás sesiones.
    @Transactional
    public void cambiarContrasena(AdministradorAutenticado sesion, CambioContrasenaDto cambio) {
        Administrador admin = administradores.findById(sesion.id()).orElseThrow(() -> ErrorNegocio.noEncontrado("Cuenta no encontrada"));
        if (!cifrado.matches(cambio.actual(), admin.getHashContrasena())) throw ErrorNegocio.invalido("La contraseña actual no es correcta");
        validarPolitica(admin.getUsuario(), cambio.nueva());
        if (cambio.nueva().equals(cambio.actual())) throw ErrorNegocio.invalido("La nueva contraseña debe ser distinta de la actual");
        admin.setHashContrasena(cifrado.encode(cambio.nueva()));
        admin.setDebeCambiarContrasena(false);
        admin.setContrasenaCambiadaEn(reloj.instant());
        sesiones.borrarOtras(admin.getId(), sesion.hashSesion());
        auditoria.registrar(sesion, "CAMBIAR_CONTRASENA", "ADMINISTRADOR", admin.getId(), null);
    }

    // Política mínima: 12–128 caracteres y como mucho 72 bytes, sin contener el usuario y con al menos letras y números.
    static void validarPolitica(String usuario, String contrasena) {
        if (contrasena.length() < 12 || contrasena.length() > 128) throw ErrorNegocio.invalido("La contraseña debe tener entre 12 y 128 caracteres");
        // BCrypt solo admite 72 bytes: más larga (p. ej. con muchas letras acentuadas) se rechaza en vez de fallar con 500.
        if (contrasena.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) throw ErrorNegocio.invalido("La contraseña es demasiado larga (máximo 72 bytes; las letras acentuadas ocupan 2)");
        if (contrasena.toLowerCase(Locale.ROOT).contains(usuario.toLowerCase(Locale.ROOT))) throw ErrorNegocio.invalido("La contraseña no puede contener el usuario");
        if (!contrasena.matches(".*\\p{L}.*") || !contrasena.matches(".*\\d.*")) throw ErrorNegocio.invalido("La contraseña debe combinar letras y números");
    }

    // Alta por CLI: crea el administrador con una contraseña aleatoria que se muestra una sola vez y debe cambiarse.
    @Transactional
    public String crearAdministrador(String usuario, String nombreVisible) {
        String normalizado = usuario.strip().toLowerCase(Locale.ROOT);
        if (!normalizado.matches("[a-z0-9._-]{3,60}")) throw ErrorNegocio.invalido("Usuario inválido: 3–60 caracteres a-z, 0-9, punto, guion o guion bajo");
        if (administradores.findByUsuario(normalizado).isPresent()) throw ErrorNegocio.conflicto("Ya existe un administrador con ese usuario");
        String contrasena = TokenSeguro.generarContrasena(20);
        Administrador admin = administradores.save(new Administrador(normalizado, nombreVisible == null || nombreVisible.isBlank() ? normalizado : nombreVisible.strip(),
                cifrado.encode(contrasena), reloj.instant()));
        auditoria.registrarComo(admin.getId(), "cli", "CREAR_ADMINISTRADOR", "ADMINISTRADOR", admin.getId(), null);
        return contrasena;
    }

    // Recuperación por CLI: genera una contraseña temporal y cierra todas sus sesiones. Los bloqueos por origen viven en la
    // memoria del servidor en marcha (el CLI es otro proceso), así que no los levanta: caducan solos a los 15 minutos.
    @Transactional
    public String restablecerContrasena(String usuario) {
        Administrador admin = administradores.findByUsuario(usuario.strip().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> ErrorNegocio.noEncontrado("No existe ese administrador"));
        String contrasena = TokenSeguro.generarContrasena(20);
        admin.setHashContrasena(cifrado.encode(contrasena));
        admin.setDebeCambiarContrasena(true);
        admin.setIntentosFallidos(0);
        admin.setBloqueadoHasta(null);
        admin.setActivo(true);
        admin.setContrasenaCambiadaEn(reloj.instant());
        sesiones.borrarOtras(admin.getId(), "");
        auditoria.registrarComo(admin.getId(), "cli", "RESTABLECER_CONTRASENA", "ADMINISTRADOR", admin.getId(), null);
        return contrasena;
    }

    // Purga periódica de sesiones caducadas para no acumular filas.
    @Scheduled(fixedDelayString = "PT30M", initialDelayString = "PT5M")
    @Transactional
    public void limpiarSesionesCaducadas() {
        Instant ahora = reloj.instant();
        int borradas = sesiones.borrarCaducadas(ahora, ahora.minus(INACTIVIDAD_MAXIMA));
        if (borradas > 0) log.info("operacion=limpiar_sesiones borradas={}", borradas);
    }

    private static ErrorNegocio credencialesInvalidas() {
        return new ErrorNegocio(HttpStatus.UNAUTHORIZED, "NO_AUTENTICADO", MENSAJE_CREDENCIALES);
    }

    private static AdministradorDto convertir(Administrador a) {
        return new AdministradorDto(a.getUsuario(), a.getNombreVisible(), a.isDebeCambiarContrasena());
    }
}
