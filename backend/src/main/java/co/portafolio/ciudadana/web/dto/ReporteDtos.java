package co.portafolio.ciudadana.web.dto;

import co.portafolio.ciudadana.domain.Categoria;
import co.portafolio.ciudadana.domain.EstadoReporte;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

public final class ReporteDtos {

    private ReporteDtos() {
    }

    public record CrearReporteRequest(
            @NotNull Categoria categoria,
            @NotBlank @Size(min = 10, max = 500) String descripcion,
            @NotNull @DecimalMin("-90") @DecimalMax("90") Double latitud,
            @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitud,
            @Size(max = 200) String direccion) {
    }

    public record EditarReporteRequest(
            @NotNull Categoria categoria,
            @NotBlank @Size(min = 10, max = 500) String descripcion) {
    }

    public record CambioEstadoRequest(@NotNull EstadoReporte estado, @NotBlank @Size(min = 5, max = 500) String comentario) {
    }

    public record ComentarioRequest(@NotBlank @Size(min = 5, max = 500) String comentario) {
    }

    public record DuplicadoRequest(@NotNull Long reporteOriginalId, @NotBlank @Size(min = 5, max = 500) String comentario) {
    }

    public record ReporteResumen(
            Long id, Categoria categoria, String descripcion, double latitud, double longitud, EstadoReporte estado,
            int votos, boolean votadoPorMi, boolean esMio, String fotoUrl, LocalDateTime creadoEn, Double distanciaKm) {
    }

    public record HistorialItem(EstadoReporte estadoAnterior, EstadoReporte estadoNuevo, String comentario,
            String autor, LocalDateTime fecha) {
    }

    public record ReporteDetalle(
            Long id, Categoria categoria, String descripcion, double latitud, double longitud, String direccion,
            EstadoReporte estado, int votos, boolean votadoPorMi, boolean esMio, boolean editable, boolean puedeVotar,
            String autor, List<String> fotos, Long duplicadoDeId, LocalDateTime creadoEn, LocalDateTime actualizadoEn,
            List<HistorialItem> historial, List<EstadoReporte> estadosSiguientes) {
    }

    public record NotificacionResponse(Long id, Long reporteId, String mensaje, boolean leida, LocalDateTime fecha) {
    }
}
