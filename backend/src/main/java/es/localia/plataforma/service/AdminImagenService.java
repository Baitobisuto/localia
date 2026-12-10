package es.localia.plataforma.service;

import es.localia.plataforma.dto.AdminComercioDtos.SubidaDto;
import es.localia.plataforma.dto.AdminImagenDtos.*;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.entity.Comercio;
import es.localia.plataforma.entity.ImagenComercio;
import es.localia.plataforma.entity.ImagenSubida;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.repository.ComercioRepository;
import es.localia.plataforma.repository.ImagenComercioRepository;
import es.localia.plataforma.repository.ImagenSubidaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

// Ciclo de vida de las fotos: subida (pendiente) → aprobación (publicada en imagen_comercio) o rechazo; edición, orden y retirada.
// Publicar una foto nunca requiere migraciones ni despliegues.
@Service
public class AdminImagenService {
    static final int MAXIMO_BYTES = 5 * 1024 * 1024;
    static final int MAXIMO_LADO = 4096;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final ComercioRepository comercios;
    private final ImagenSubidaRepository subidas;
    private final ImagenComercioRepository imagenes;
    private final AlmacenMedios almacen;
    private final AuditoriaService auditoria;
    private final Clock reloj;

    public AdminImagenService(ComercioRepository comercios, ImagenSubidaRepository subidas, ImagenComercioRepository imagenes,
                              AlmacenMedios almacen, AuditoriaService auditoria, Clock reloj) {
        this.comercios = comercios;
        this.subidas = subidas;
        this.imagenes = imagenes;
        this.almacen = almacen;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    // Valida las dos variantes WebP y los derechos, guarda los ficheros con nombre aleatorio y deja la foto pendiente de revisión.
    @Transactional
    public SubidaDto subir(AdministradorAutenticado admin, Long comercioId, byte[] grande, byte[] pequena, MetadatosImagenDto m) {
        Comercio comercio = comercios.findById(comercioId).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado el negocio"));
        if (m.fuenteUrl() == null && m.autorizacionPublicacion() == null) {
            throw ErrorNegocio.invalido("Indica la URL de la fuente o la autorización de publicación del titular");
        }
        if ("LICENCIA_LIBRE".equals(m.estadoPermiso()) && m.fuenteUrl() == null) throw ErrorNegocio.invalido("Una foto con licencia libre necesita la URL de su fuente");
        ValidadorWebp.Dimensiones dGrande = validarVariante(grande, 1280);
        validarVariante(pequena, 640);
        String fichero = nombreAleatorio();
        almacen.guardar(fichero + "-1280.webp", grande);
        almacen.guardar(fichero + "-640.webp", pequena);
        ImagenSubida s = subidas.save(new ImagenSubida(comercio, fichero, dGrande.ancho(), dGrande.alto(), grande.length, sha256(grande),
                m.textoAlternativo(), m.estadoPermiso(), m.autor(), m.licencia(), m.fuenteUrl(), m.autorizacionPublicacion(),
                m.requisitosAtribucion(), m.fechaCaptura(), m.muestraEstablecimiento(), admin.usuario(), reloj.instant()));
        auditoria.registrar(admin, "SUBIR_FOTO", "COMERCIO", comercioId, "Subida #" + s.getId() + " (" + m.estadoPermiso() + ")");
        return AdminComercioService.convertirSubida(s);
    }

    // Comprueba tamaño, firma, dimensiones y ancho máximo de cada variante.
    private static ValidadorWebp.Dimensiones validarVariante(byte[] datos, int anchoMaximo) {
        if (datos == null || datos.length == 0) throw ErrorNegocio.invalido("Falta una de las variantes de la imagen");
        if (datos.length > MAXIMO_BYTES) throw new ErrorNegocio(HttpStatus.PAYLOAD_TOO_LARGE, "IMAGEN_DEMASIADO_GRANDE", "La imagen supera 5 MB");
        ValidadorWebp.Dimensiones d = ValidadorWebp.validar(datos);
        if (d.ancho() > anchoMaximo || d.alto() > MAXIMO_LADO || d.ancho() < 16 || d.alto() < 16) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "IMAGEN_INVALIDA", "Dimensiones no admitidas para la variante de " + anchoMaximo + " px");
        }
        return d;
    }

    // Publica una subida pendiente: crea la foto pública con su procedencia, al final de la galería o como portada.
    @Transactional
    public void aprobar(AdministradorAutenticado admin, Long subidaId, boolean portada) {
        ImagenSubida s = buscarPendiente(subidaId);
        Comercio c = s.getComercio();
        List<ImagenComercio> actuales = imagenes.findByComercioIdOrderByOrdenAscIdAsc(c.getId());
        int orden = portada ? 0 : actuales.stream().mapToInt(ImagenComercio::getOrden).max().orElse(-1) + 1;
        if (portada) for (int i = 0; i < actuales.size(); i++) actuales.get(i).setOrden(i + 1);
        ImagenComercio publicada = imagenes.save(new ImagenComercio(c, almacen.urlPublica(s.getFichero() + "-1280.webp"), s.getTextoAlternativo(),
                orden, s.getEstadoPermiso(), s.getAutor(), s.getLicencia(), s.getFuenteUrl(), s.getAutorizacionPublicacion(),
                s.getRequisitosAtribucion(), LocalDate.now(reloj.withZone(ZoneId.of("Europe/Madrid"))), s.getChecksumSha256(),
                s.isMuestraEstablecimiento(), s.getFechaCaptura()));
        s.setEstado("APROBADA");
        s.setImagenComercioId(publicada.getId());
        s.setRevisadaEn(reloj.instant());
        auditoria.registrar(admin, "APROBAR_FOTO", "COMERCIO", c.getId(), "Subida #" + subidaId + (portada ? " como portada" : ""));
    }

    // Rechaza una subida pendiente con su motivo; el fichero no se sirve nunca.
    @Transactional
    public void rechazar(AdministradorAutenticado admin, Long subidaId, String motivo) {
        ImagenSubida s = buscarPendiente(subidaId);
        s.setEstado("RECHAZADA");
        s.setMotivoRechazo(motivo);
        s.setRevisadaEn(reloj.instant());
        auditoria.registrar(admin, "RECHAZAR_FOTO", "COMERCIO", s.getComercio().getId(), "Subida #" + subidaId + ": " + motivo);
    }

    // Edita la descripción y los datos de atribución de una foto publicada.
    @Transactional
    public void editar(AdministradorAutenticado admin, Long comercioId, Long imagenId, EdicionImagenDto d) {
        ImagenComercio i = buscarImagen(comercioId, imagenId);
        if ("ILUSTRACION".equals(i.getEstadoPermiso())) throw ErrorNegocio.conflicto("Las ilustraciones no tienen datos de atribución editables");
        i.setTextoAlternativo(d.textoAlternativo());
        i.setAutor(d.autor());
        i.setLicencia(d.licencia());
        i.setRequisitosAtribucion(es.localia.plataforma.dto.NormalizacionSolicitud.limpiar(d.requisitosAtribucion()));
        i.setFechaCaptura(d.fechaCaptura());
        i.setMuestraEstablecimiento(d.muestraEstablecimiento());
        auditoria.registrar(admin, "EDITAR_FOTO", "COMERCIO", comercioId, "Foto #" + imagenId);
    }

    // Reordena la galería; la primera foto pasa a ser la portada. Debe incluir exactamente las fotos actuales.
    @Transactional
    public void reordenar(AdministradorAutenticado admin, Long comercioId, List<Long> ids) {
        List<ImagenComercio> actuales = imagenes.findByComercioIdOrderByOrdenAscIdAsc(comercioId);
        Set<Long> esperados = new HashSet<>();
        actuales.forEach(i -> esperados.add(i.getId()));
        if (ids.size() != esperados.size() || !esperados.equals(new HashSet<>(ids))) throw ErrorNegocio.invalido("La lista de fotos no coincide con la galería actual");
        Map<Long, ImagenComercio> porId = new HashMap<>();
        actuales.forEach(i -> porId.put(i.getId(), i));
        for (int n = 0; n < ids.size(); n++) porId.get(ids.get(n)).setOrden(n);
        auditoria.registrar(admin, "ORDENAR_FOTOS", "COMERCIO", comercioId, null);
    }

    // Retira una foto publicada (deja de servirse); el fichero se conserva en disco para poder recuperarla desde la copia.
    @Transactional
    public void retirar(AdministradorAutenticado admin, Long comercioId, Long imagenId) {
        ImagenComercio i = buscarImagen(comercioId, imagenId);
        subidas.findByImagenComercioId(imagenId).ifPresent(s -> s.setImagenComercioId(null));
        imagenes.delete(i);
        auditoria.registrar(admin, "RETIRAR_FOTO", "COMERCIO", comercioId, "Foto #" + imagenId + " " + i.getUrl());
    }

    // Variante reducida de una subida para la vista previa del panel (incluidas las pendientes).
    @Transactional(readOnly = true)
    public byte[] vistaPrevia(Long subidaId) {
        ImagenSubida s = subidas.findById(subidaId).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado la imagen"));
        return almacen.leer(s.getFichero() + "-640.webp").orElseThrow(() -> ErrorNegocio.noEncontrado("El fichero de la imagen no está disponible"));
    }

    // Fichero público: solo variantes de fotos aprobadas y todavía publicadas.
    @Transactional(readOnly = true)
    public Optional<byte[]> leerPublica(String nombre) {
        if (!AlmacenMedios.NOMBRE.matcher(nombre).matches()) return Optional.empty();
        return subidas.findByFichero(nombre.substring(0, 32))
                .filter(s -> "APROBADA".equals(s.getEstado()) && s.getImagenComercioId() != null)
                .flatMap(s -> almacen.leer(nombre));
    }

    private ImagenSubida buscarPendiente(Long id) {
        ImagenSubida s = subidas.findById(id).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado la imagen"));
        if (!"PENDIENTE".equals(s.getEstado())) throw ErrorNegocio.conflicto("La imagen ya fue revisada");
        return s;
    }

    private ImagenComercio buscarImagen(Long comercioId, Long imagenId) {
        ImagenComercio i = imagenes.findById(imagenId).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado la foto"));
        if (!i.getComercio().getId().equals(comercioId)) throw ErrorNegocio.noEncontrado("No se ha encontrado la foto");
        return i;
    }

    private static String nombreAleatorio() {
        byte[] bytes = new byte[16];
        ALEATORIO.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private static String sha256(byte[] datos) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(datos)); }
        catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
