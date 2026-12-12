package co.portafolio.ciudadana.web;

import co.portafolio.ciudadana.domain.Categoria;
import co.portafolio.ciudadana.domain.EstadoReporte;
import co.portafolio.ciudadana.security.UsuarioAutenticado;
import co.portafolio.ciudadana.service.FotoAlmacen;
import co.portafolio.ciudadana.service.NotificacionService;
import co.portafolio.ciudadana.service.ReporteService;
import co.portafolio.ciudadana.web.dto.ReporteDtos.CambioEstadoRequest;
import co.portafolio.ciudadana.web.dto.ReporteDtos.ComentarioRequest;
import co.portafolio.ciudadana.web.dto.ReporteDtos.CrearReporteRequest;
import co.portafolio.ciudadana.web.dto.ReporteDtos.DuplicadoRequest;
import co.portafolio.ciudadana.web.dto.ReporteDtos.EditarReporteRequest;
import co.portafolio.ciudadana.web.dto.ReporteDtos.NotificacionResponse;
import co.portafolio.ciudadana.web.dto.ReporteDtos.ReporteDetalle;
import co.portafolio.ciudadana.web.dto.ReporteDtos.ReporteResumen;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@Tag(name = "Reportes")
public class ReporteController {

    private static final Pattern NOMBRE_FOTO = Pattern.compile("[a-f0-9-]{36}\\.(jpg|png|webp)");

    private final ReporteService reportes;
    private final NotificacionService notificaciones;
    private final FotoAlmacen almacen;

    public ReporteController(ReporteService reportes, NotificacionService notificaciones, FotoAlmacen almacen) {
        this.reportes = reportes;
        this.notificaciones = notificaciones;
        this.almacen = almacen;
    }

    @PostMapping(value = "/api/reportes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ReporteDetalle crear(@AuthenticationPrincipal UsuarioAutenticado u,
            @Valid @RequestPart("datos") CrearReporteRequest datos,
            @RequestPart(value = "foto", required = false) MultipartFile foto) {
        return reportes.crear(u, datos, foto);
    }

    @GetMapping("/api/reportes")
    public List<ReporteResumen> cercanos(@AuthenticationPrincipal UsuarioAutenticado u,
            @RequestParam double lat, @RequestParam double lng,
            @RequestParam(defaultValue = "2") double radioKm,
            @RequestParam(required = false) Categoria categoria,
            @RequestParam(required = false) EstadoReporte estado) {
        return reportes.cercanos(u, lat, lng, radioKm, categoria, estado);
    }

    @GetMapping("/api/reportes/mios")
    public List<ReporteResumen> mios(@AuthenticationPrincipal UsuarioAutenticado u) {
        return reportes.mios(u);
    }

    @GetMapping("/api/reportes/{id}")
    public ReporteDetalle detalle(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id) {
        return reportes.detalle(u, id);
    }

    @PutMapping("/api/reportes/{id}")
    public ReporteDetalle editar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id,
            @Valid @RequestBody EditarReporteRequest r) {
        return reportes.editar(u, id, r);
    }

    @PostMapping("/api/reportes/{id}/votos")
    public ReporteDetalle votar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id) {
        return reportes.votar(u, id);
    }

    @PostMapping("/api/reportes/{id}/estado")
    public ReporteDetalle cambiarEstado(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id,
            @Valid @RequestBody CambioEstadoRequest r) {
        return reportes.cambiarEstado(u, id, r.estado(), r.comentario());
    }

    @PostMapping("/api/reportes/{id}/reabrir")
    public ReporteDetalle reabrir(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id,
            @Valid @RequestBody ComentarioRequest r) {
        return reportes.reabrir(u, id, r.comentario());
    }

    @PostMapping("/api/reportes/{id}/duplicado")
    public ReporteDetalle duplicado(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id,
            @Valid @RequestBody DuplicadoRequest r) {
        return reportes.marcarDuplicado(u, id, r.reporteOriginalId(), r.comentario());
    }

    @GetMapping("/api/notificaciones")
    public List<NotificacionResponse> notificaciones(@AuthenticationPrincipal UsuarioAutenticado u) {
        return notificaciones.recientes(u.id());
    }

    @PostMapping("/api/notificaciones/pendientes")
    public List<NotificacionResponse> pendientes(@AuthenticationPrincipal UsuarioAutenticado u) {
        return notificaciones.pendientes(u.id());
    }

    @GetMapping("/api/fotos/{nombre}")
    public ResponseEntity<Resource> foto(@PathVariable String nombre) throws IOException {
        if (!NOMBRE_FOTO.matcher(nombre).matches()) {
            return ResponseEntity.notFound().build();
        }
        Path ruta = almacen.ruta(nombre);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(Files.probeContentType(ruta) == null ? "image/jpeg" : Files.probeContentType(ruta)))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                .body(new FileSystemResource(ruta));
    }
}
