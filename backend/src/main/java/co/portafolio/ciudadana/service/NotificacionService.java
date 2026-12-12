package co.portafolio.ciudadana.service;

import co.portafolio.ciudadana.repository.NotificacionRepository;
import co.portafolio.ciudadana.web.dto.ReporteDtos.NotificacionResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificacionService {

    private final NotificacionRepository notificaciones;

    public NotificacionService(NotificacionRepository notificaciones) {
        this.notificaciones = notificaciones;
    }

    @Transactional(readOnly = true)
    public List<NotificacionResponse> recientes(Long usuarioId) {
        return notificaciones.findTop50ByUsuarioIdOrderByFechaDesc(usuarioId).stream()
                .map(n -> new NotificacionResponse(n.getId(), n.getReporte().getId(), n.getMensaje(), n.isLeida(), n.getFecha()))
                .toList();
    }

    @Transactional
    public List<NotificacionResponse> pendientes(Long usuarioId) {
        List<NotificacionResponse> nuevas = notificaciones.findByUsuarioIdAndLeidaFalseOrderByFechaAsc(usuarioId).stream()
                .map(n -> new NotificacionResponse(n.getId(), n.getReporte().getId(), n.getMensaje(), false, n.getFecha()))
                .toList();
        if (!nuevas.isEmpty()) {
            notificaciones.marcarLeidas(usuarioId, nuevas.stream().map(NotificacionResponse::id).toList());
        }
        return nuevas;
    }
}
