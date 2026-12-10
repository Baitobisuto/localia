package es.localia.plataforma.service;

import es.localia.plataforma.RelojPrueba;
import es.localia.plataforma.dto.AdminSesionDtos.CambioContrasenaDto;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.entity.Administrador;
import es.localia.plataforma.entity.SesionAdministrador;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.repository.AdministradorRepository;
import es.localia.plataforma.repository.SesionAdministradorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AutenticacionServiceTest {
    private final AdministradorRepository administradores = mock(AdministradorRepository.class);
    private final SesionAdministradorRepository sesiones = mock(SesionAdministradorRepository.class);
    private final AuditoriaService auditoria = mock(AuditoriaService.class);
    private final RelojPrueba reloj = new RelojPrueba(Instant.parse("2026-12-10T10:00:00Z"));
    private AutenticacionService servicio;
    private Administrador admin;

    @BeforeEach
    void preparar() {
        servicio = new AutenticacionService(administradores, sesiones, auditoria, reloj);
        admin = new Administrador("propietario", "Propietario", new BCryptPasswordEncoder(4).encode("clave-correcta-2026"), reloj.instant());
        when(administradores.findByUsuario("propietario")).thenReturn(Optional.of(admin));
        when(sesiones.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void iniciaSesionGuardandoSoloLaHuellaDelToken() {
        var sesion = servicio.iniciarSesion("Propietario", "clave-correcta-2026", "cliente:198.51.100.1");
        ArgumentCaptor<SesionAdministrador> guardada = ArgumentCaptor.forClass(SesionAdministrador.class);
        verify(sesiones).save(guardada.capture());
        assertThat(guardada.getValue().getHashToken()).isEqualTo(TokenSeguro.huella(sesion.token())).isNotEqualTo(sesion.token());
        assertThat(sesion.expiraEn()).isEqualTo(reloj.instant().plus(Duration.ofHours(12)));
        assertThat(sesion.administrador().debeCambiarContrasena()).isTrue();
    }

    @Test
    void bloqueaElOrigenTrasCincoFallosAunqueLaContrasenaSeaCorrectaDespues() {
        String atacante = "cliente:203.0.113.9";
        for (int i = 0; i < AutenticacionService.MAXIMO_INTENTOS; i++) {
            assertThatThrownBy(() -> servicio.iniciarSesion("propietario", "incorrecta", atacante)).isInstanceOf(ErrorNegocio.class);
        }
        assertThatThrownBy(() -> servicio.iniciarSesion("propietario", "clave-correcta-2026", atacante)).isInstanceOf(ErrorNegocio.class);
        assertThat(admin.getBloqueadoHasta()).isNull();
        verify(auditoria).registrarComo(any(), eq("propietario"), eq("BLOQUEAR_ACCESO"), any(), any(), any());
        reloj.avanzar(AutenticacionService.BLOQUEO.plusSeconds(1));
        assertThat(servicio.iniciarSesion("propietario", "clave-correcta-2026", atacante).token()).isNotBlank();
        assertThat(admin.getIntentosFallidos()).isZero();
    }

    // Regresión del hallazgo M3: los fallos desde un origen no impiden el acceso del administrador desde otro.
    @Test
    void unAtacanteNoBloqueaAlAdministradorDesdeOtroOrigen() {
        for (int i = 0; i < AutenticacionService.MAXIMO_INTENTOS * 3; i++) {
            assertThatThrownBy(() -> servicio.iniciarSesion("propietario", "incorrecta", "cliente:203.0.113.9")).isInstanceOf(ErrorNegocio.class);
        }
        assertThat(servicio.iniciarSesion("propietario", "clave-correcta-2026", "cliente:198.51.100.1").token()).isNotBlank();
    }

    // Revisión de M3 (N1): un ataque distribuido no bloquea la cuenta; solo deja un intento por origen y el administrador,
    // desde un origen sin fallos, sigue entrando. Nada se persiste como bloqueo de la cuenta.
    @Test
    void bajoAtaqueDistribuidoCadaOrigenTieneUnIntentoPeroElAdministradorEntra() {
        for (int i = 0; i < AutenticacionService.MAXIMO_INTENTOS_CUENTA; i++) {
            String origen = "cliente:203.0.113." + (i % 10);
            assertThatThrownBy(() -> servicio.iniciarSesion("propietario", "incorrecta", origen)).isInstanceOf(ErrorNegocio.class);
        }
        assertThat(admin.getBloqueadoHasta()).isNull();
        assertThatThrownBy(() -> servicio.iniciarSesion("propietario", "incorrecta", "cliente:192.0.2.7")).isInstanceOf(ErrorNegocio.class);
        assertThatThrownBy(() -> servicio.iniciarSesion("propietario", "clave-correcta-2026", "cliente:192.0.2.7")).isInstanceOf(ErrorNegocio.class);
        assertThat(servicio.iniciarSesion("propietario", "clave-correcta-2026", "cliente:198.51.100.1").token()).isNotBlank();
    }

    @Test
    void usuarioInexistenteYContrasenaErroneaDanElMismoError() {
        var inexistente = catchThrowableOfType(() -> servicio.iniciarSesion("nadie", "x", null), ErrorNegocio.class);
        var erronea = catchThrowableOfType(() -> servicio.iniciarSesion("propietario", "x", null), ErrorNegocio.class);
        assertThat(inexistente.getMessage()).isEqualTo(erronea.getMessage());
        assertThat(inexistente.getEstado().value()).isEqualTo(401);
    }

    @Test
    void rechazaSesionesCaducadasPorInactividadOTiempoAbsoluto() {
        SesionAdministrador sesion = new SesionAdministrador(admin, TokenSeguro.huella("token-de-prueba-0123456789"), reloj.instant(), reloj.instant().plus(Duration.ofHours(12)));
        when(sesiones.findByHashToken(TokenSeguro.huella("token-de-prueba-0123456789"))).thenReturn(Optional.of(sesion));
        reloj.avanzar(Duration.ofMinutes(90));
        assertThat(servicio.validarSesion("token-de-prueba-0123456789")).isPresent();
        reloj.avanzar(Duration.ofHours(2).plusMinutes(1));
        assertThat(servicio.validarSesion("token-de-prueba-0123456789")).isEmpty();
        verify(sesiones).delete(sesion);
    }

    @Test
    void cambiarContrasenaExigePoliticaYCierraOtrasSesiones() {
        when(administradores.findById(any())).thenReturn(Optional.of(admin));
        var sesion = new AdministradorAutenticado(1L, "propietario", "Propietario", true, "hash-actual");
        assertThatThrownBy(() -> servicio.cambiarContrasena(sesion, new CambioContrasenaDto("clave-correcta-2026", "corta1"))).isInstanceOf(ErrorNegocio.class);
        assertThatThrownBy(() -> servicio.cambiarContrasena(sesion, new CambioContrasenaDto("clave-correcta-2026", "propietario-2026-x"))).isInstanceOf(ErrorNegocio.class);
        assertThatThrownBy(() -> servicio.cambiarContrasena(sesion, new CambioContrasenaDto("mal", "Nueva-clave-segura-99"))).isInstanceOf(ErrorNegocio.class);
        servicio.cambiarContrasena(sesion, new CambioContrasenaDto("clave-correcta-2026", "Nueva-clave-segura-99"));
        assertThat(admin.isDebeCambiarContrasena()).isFalse();
        verify(sesiones).borrarOtras(any(), eq("hash-actual"));
    }

    @Test
    void elAltaPorCliGeneraContrasenaAleatoriaYValidaElUsuario() {
        when(administradores.findByUsuario("nuevo.admin")).thenReturn(Optional.empty());
        when(administradores.save(any())).thenAnswer(i -> i.getArgument(0));
        String contrasena = servicio.crearAdministrador("Nuevo.Admin", null);
        assertThat(contrasena).hasSize(20);
        assertThatThrownBy(() -> servicio.crearAdministrador("a", null)).isInstanceOf(ErrorNegocio.class);
        assertThatThrownBy(() -> servicio.crearAdministrador("propietario", null)).isInstanceOf(ErrorNegocio.class);
    }

    // Regresión del hallazgo B6: más de 72 bytes (límite de BCrypt) se rechaza con un error de validación, no con un 500.
    @org.junit.jupiter.api.Test
    void rechazaContrasenasDeMasDe72Bytes() {
        org.junit.jupiter.api.Assertions.assertThrows(es.localia.plataforma.exception.ErrorNegocio.class,
                () -> AutenticacionService.validarPolitica("admin", "ñ".repeat(39) + "1"));
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> AutenticacionService.validarPolitica("admin", "clave-larga-2027"));
    }
}
