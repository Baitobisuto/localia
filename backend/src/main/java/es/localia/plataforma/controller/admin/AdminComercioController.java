package es.localia.plataforma.controller.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.localia.plataforma.config.AutorizacionApiFilter;
import es.localia.plataforma.dto.AdminComercioDtos.*;
import es.localia.plataforma.dto.AdminImagenDtos.*;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.Pagina;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.service.AdminComercioService;
import es.localia.plataforma.service.AdminImagenService;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.constraints.*;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/admin/comercios")
public class AdminComercioController {
    private static final String ADMIN = AutorizacionApiFilter.ATRIBUTO_ADMIN;
    private final AdminComercioService servicio;
    private final AdminImagenService imagenes;
    private final ObjectMapper json;
    private final Validator validador;

    public AdminComercioController(AdminComercioService servicio, AdminImagenService imagenes, ObjectMapper json, Validator validador) {
        this.servicio = servicio;
        this.imagenes = imagenes;
        this.json = json;
        this.validador = validador;
    }

    // Listado paginado con búsqueda por nombre, slug o teléfono y filtros de municipio, categoría y estado.
    @GetMapping
    public Pagina<ComercioFilaDto> listar(@RequestParam(defaultValue = "") @Size(max = 120) String buscar,
                                          @RequestParam(required = false) Long municipioId, @RequestParam(required = false) Long categoriaId,
                                          @RequestParam(defaultValue = "TODOS") @Pattern(regexp = "[A-Z_]{1,20}") String estado,
                                          @RequestParam(defaultValue = "0") @Min(0) int pagina,
                                          @RequestParam(defaultValue = "25") @Min(1) @Max(100) int tamano) {
        return servicio.listar(buscar, municipioId, categoriaId, estado, pagina, tamano);
    }

    // Posibles duplicados (mismo nombre o teléfono en el mismo municipio).
    @GetMapping("/duplicados")
    public List<PosibleDuplicadoDto> duplicados() { return servicio.detectarDuplicados(); }

    @GetMapping("/{id}")
    public ComercioAdminDto obtener(@PathVariable Long id) { return servicio.obtener(id); }

    @PostMapping
    public ResponseEntity<ComercioAdminDto> crear(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @Valid @RequestBody ComercioEntradaDto datos) {
        return ResponseEntity.status(201).body(servicio.crear(admin, datos));
    }

    @PutMapping("/{id}")
    public ComercioAdminDto actualizar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody ComercioEntradaDto datos) {
        return servicio.actualizar(admin, id, datos);
    }

    @PostMapping("/{id}/fuentes")
    public ComercioAdminDto anadirFuente(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody FuenteEntradaDto fuente) {
        return servicio.anadirFuente(admin, id, fuente);
    }

    @PutMapping("/{id}/horarios")
    public ComercioAdminDto guardarHorarios(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody HorariosEntradaDto datos) {
        return servicio.guardarHorarios(admin, id, datos);
    }

    @PostMapping("/{id}/duplicar")
    public ResponseEntity<ComercioAdminDto> duplicar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id) {
        return ResponseEntity.status(201).body(servicio.duplicar(admin, id));
    }

    // Envía a la papelera (borrado lógico).
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id) {
        servicio.eliminar(admin, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/restaurar")
    public ComercioAdminDto restaurar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id) {
        return servicio.restaurar(admin, id);
    }

    // Borrado definitivo con confirmación explícita del slug.
    @PostMapping("/{id}/borrar-definitivamente")
    public ResponseEntity<Void> eliminarDefinitivamente(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id,
                                                        @Valid @RequestBody ConfirmacionDto confirmacion) {
        servicio.eliminarDefinitivamente(admin, id, confirmacion.confirmacion());
        return ResponseEntity.noContent().build();
    }

    // Fusiona esta ficha (origen) en la de destino.
    @PostMapping("/{id}/fusionar")
    public ComercioAdminDto fusionar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody FusionDto fusion) {
        return servicio.fusionar(admin, id, fusion.destinoId());
    }

    // Recibe las dos variantes WebP generadas por el panel y los metadatos de derechos; queda pendiente de revisión.
    @PostMapping(path = "/{id}/imagenes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SubidaDto> subirImagen(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id,
                                                 @RequestPart("imagen1280") MultipartFile grande, @RequestPart("imagen640") MultipartFile pequena,
                                                 @RequestParam("metadatos") String metadatos) throws IOException {
        MetadatosImagenDto datos;
        try { datos = json.readValue(metadatos, MetadatosImagenDto.class); }
        catch (IOException e) { throw ErrorNegocio.invalido("Metadatos de la imagen no válidos"); }
        var errores = validador.validate(datos);
        if (!errores.isEmpty()) throw ErrorNegocio.invalido("Revisa estos campos: " + String.join(", ",
                errores.stream().map(e -> e.getPropertyPath().toString()).distinct().sorted().toList()));
        return ResponseEntity.status(201).body(imagenes.subir(admin, id, grande.getBytes(), pequena.getBytes(), datos));
    }

    @PutMapping("/{id}/imagenes/orden")
    public ResponseEntity<Void> ordenarImagenes(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody OrdenDto orden) {
        imagenes.reordenar(admin, id, orden.ids());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/imagenes/{imagenId}")
    public ResponseEntity<Void> editarImagen(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id,
                                             @PathVariable Long imagenId, @Valid @RequestBody EdicionImagenDto datos) {
        imagenes.editar(admin, id, imagenId, datos);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/imagenes/{imagenId}")
    public ResponseEntity<Void> retirarImagen(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @PathVariable Long imagenId) {
        imagenes.retirar(admin, id, imagenId);
        return ResponseEntity.noContent().build();
    }
}
