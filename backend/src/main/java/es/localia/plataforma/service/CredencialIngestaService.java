package es.localia.plataforma.service;

import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.CredencialAutenticada;
import es.localia.plataforma.entity.CredencialIngesta;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.repository.CredencialIngestaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
public class CredencialIngestaService {
    // Ámbitos cerrados: crear candidatos, lanzar ejecuciones programadas y leer informes. Ninguno permite administrar; solo una
    // ejecución (EJECUTAR) podría publicar si la publicación automática estuviera activada en el servidor (desactivada por defecto).
    public static final Set<String> AMBITOS = Set.of("CANDIDATOS", "EJECUTAR", "LEER_INFORMES");
    public record CredencialDto(Long id, String nombre, List<String> ambitos, boolean activa, Instant ultimoUso, Instant creadaEn, Instant revocadaEn) {}
    public record CredencialCreadaDto(CredencialDto credencial, String token) {}

    private final CredencialIngestaRepository credenciales;
    private final AuditoriaService auditoria;
    private final Clock reloj;

    public CredencialIngestaService(CredencialIngestaRepository credenciales, AuditoriaService auditoria, Clock reloj) {
        this.credenciales = credenciales;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    // Resuelve un token de automatización activo; refresca el último uso como mucho cada cinco minutos.
    @Transactional
    public Optional<CredencialAutenticada> validar(String token) {
        Optional<CredencialIngesta> encontrada = credenciales.findByHashToken(TokenSeguro.huella(token)).filter(CredencialIngesta::isActiva);
        encontrada.ifPresent(c -> {
            Instant ahora = reloj.instant();
            if (c.getUltimoUso() == null || c.getUltimoUso().plus(Duration.ofMinutes(5)).isBefore(ahora)) c.setUltimoUso(ahora);
        });
        return encontrada.map(c -> new CredencialAutenticada(c.getId(), c.getNombre(), separar(c.getAmbitos())));
    }

    // Crea una credencial con ámbitos validados y devuelve el token una única vez.
    @Transactional
    public CredencialCreadaDto crear(AdministradorAutenticado admin, String nombre, Collection<String> ambitos) {
        String limpio = nombre == null ? "" : nombre.strip();
        if (!limpio.matches("[A-Za-z0-9 ._-]{3,80}")) throw ErrorNegocio.invalido("Nombre inválido: 3–80 caracteres alfanuméricos");
        if (ambitos == null || ambitos.isEmpty() || !AMBITOS.containsAll(ambitos)) throw ErrorNegocio.invalido("Ámbitos permitidos: " + String.join(", ", new TreeSet<>(AMBITOS)));
        if (credenciales.existsByNombre(limpio)) throw ErrorNegocio.conflicto("Ya existe una credencial con ese nombre");
        String token = TokenSeguro.generar();
        CredencialIngesta c = credenciales.save(new CredencialIngesta(limpio, TokenSeguro.huella(token), String.join(",", new TreeSet<>(ambitos)), reloj.instant()));
        auditoria.registrar(admin, "CREAR_CREDENCIAL_INGESTA", "CREDENCIAL_INGESTA", c.getId(), "Ámbitos: " + c.getAmbitos());
        return new CredencialCreadaDto(convertir(c), token);
    }

    // Revoca de inmediato una credencial (desactivar la automatización sin tocar n8n).
    @Transactional
    public void revocar(AdministradorAutenticado admin, Long id) {
        CredencialIngesta c = credenciales.findById(id).orElseThrow(() -> ErrorNegocio.noEncontrado("Credencial no encontrada"));
        if (!c.isActiva()) return;
        c.setActiva(false);
        c.setRevocadaEn(reloj.instant());
        auditoria.registrar(admin, "REVOCAR_CREDENCIAL_INGESTA", "CREDENCIAL_INGESTA", id, null);
    }

    // Lista las credenciales sin exponer nunca sus huellas.
    @Transactional(readOnly = true)
    public List<CredencialDto> listar() {
        return credenciales.findAllByOrderByCreadaEnDesc().stream().map(CredencialIngestaService::convertir).toList();
    }

    private static Set<String> separar(String ambitos) {
        return Set.copyOf(Arrays.stream(ambitos.split(",")).map(String::strip).filter(a -> !a.isEmpty()).toList());
    }

    private static CredencialDto convertir(CredencialIngesta c) {
        return new CredencialDto(c.getId(), c.getNombre(), List.copyOf(new TreeSet<>(separar(c.getAmbitos()))), c.isActiva(), c.getUltimoUso(), c.getCreadaEn(), c.getRevocadaEn());
    }
}
