package co.portafolio.ciudadana.service;

import co.portafolio.ciudadana.config.AppProperties;
import co.portafolio.ciudadana.domain.CambioEstado;
import co.portafolio.ciudadana.domain.Categoria;
import co.portafolio.ciudadana.domain.EstadoReporte;
import co.portafolio.ciudadana.domain.Foto;
import co.portafolio.ciudadana.domain.Notificacion;
import co.portafolio.ciudadana.domain.ReglasReporte;
import co.portafolio.ciudadana.domain.Reporte;
import co.portafolio.ciudadana.domain.Usuario;
import co.portafolio.ciudadana.domain.Voto;
import co.portafolio.ciudadana.exception.ConflictoException;
import co.portafolio.ciudadana.exception.NoEncontradoException;
import co.portafolio.ciudadana.exception.ReglaNegocioException;
import co.portafolio.ciudadana.repository.CambioEstadoRepository;
import co.portafolio.ciudadana.repository.FotoRepository;
import co.portafolio.ciudadana.repository.NotificacionRepository;
import co.portafolio.ciudadana.repository.ReporteRepository;
import co.portafolio.ciudadana.repository.VotoRepository;
import co.portafolio.ciudadana.security.UsuarioAutenticado;
import co.portafolio.ciudadana.web.dto.ReporteDtos.CrearReporteRequest;
import co.portafolio.ciudadana.web.dto.ReporteDtos.EditarReporteRequest;
import co.portafolio.ciudadana.web.dto.ReporteDtos.HistorialItem;
import co.portafolio.ciudadana.web.dto.ReporteDtos.ReporteDetalle;
import co.portafolio.ciudadana.web.dto.ReporteDtos.ReporteResumen;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ReporteService {

    static final double RADIO_MAXIMO_KM = 20;

    private final ReporteRepository reportes;
    private final FotoRepository fotos;
    private final VotoRepository votos;
    private final CambioEstadoRepository historial;
    private final NotificacionRepository notificaciones;
    private final UsuarioService usuarios;
    private final FotoAlmacen almacen;
    private final Clock reloj;
    private final String urlFotos;

    public ReporteService(ReporteRepository reportes, FotoRepository fotos, VotoRepository votos,
            CambioEstadoRepository historial, NotificacionRepository notificaciones, UsuarioService usuarios,
            FotoAlmacen almacen, Clock reloj, AppProperties props) {
        this.reportes = reportes;
        this.fotos = fotos;
        this.votos = votos;
        this.historial = historial;
        this.notificaciones = notificaciones;
        this.usuarios = usuarios;
        this.almacen = almacen;
        this.reloj = reloj;
        this.urlFotos = props.fotos().urlBase();
    }

    @Transactional
    public ReporteDetalle crear(UsuarioAutenticado actor, CrearReporteRequest r, MultipartFile foto) {
        if (!ReglasReporte.ubicacionValida(r.latitud(), r.longitud())) {
            throw new ReglaNegocioException("UBICACION_REQUERIDA", "El reporte necesita una ubicación válida");
        }
        FotoAlmacen.Guardada guardada = almacen.guardar(foto);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int estado) {
                if (estado == STATUS_ROLLED_BACK) {
                    almacen.eliminar(guardada.nombreArchivo());
                }
            }
        });

        Usuario autor = usuarios.obtener(actor.id());
        LocalDateTime ahora = ahora();
        Reporte rep = new Reporte();
        rep.setAutor(autor);
        rep.setCategoria(r.categoria());
        rep.setDescripcion(r.descripcion().trim());
        rep.setLatitud(r.latitud());
        rep.setLongitud(r.longitud());
        rep.setDireccion(r.direccion());
        rep.setEstado(EstadoReporte.RECIBIDO);
        rep.setCreadoEn(ahora);
        rep.setActualizadoEn(ahora);
        reportes.save(rep);

        Foto f = new Foto();
        f.setReporte(rep);
        f.setNombreArchivo(guardada.nombreArchivo());
        f.setTipoContenido(guardada.tipoContenido());
        f.setBytes(guardada.bytes());
        f.setCreadaEn(ahora);
        fotos.save(f);

        registrarCambio(rep, autor, null, EstadoReporte.RECIBIDO, "Reporte creado");
        return detalle(actor, rep.getId());
    }

    @Transactional(readOnly = true)
    public List<ReporteResumen> cercanos(UsuarioAutenticado actor, double lat, double lon, double radioKm,
            Categoria categoria, EstadoReporte estado) {
        if (!ReglasReporte.ubicacionValida(lat, lon)) {
            throw new ReglaNegocioException("UBICACION_INVALIDA", "Coordenadas inválidas");
        }
        double radio = Math.min(Math.max(radioKm, 0.1), RADIO_MAXIMO_KM);
        double[] caja = ReglasReporte.cajaDelimitadora(lat, lon, radio);
        List<Reporte> enArea = reportes.enArea(caja[0], caja[1], caja[2], caja[3], categoria, estado);
        Set<Long> votados = votados(actor, enArea);
        return enArea.stream()
                .map(r -> resumen(actor, r, votados, ReglasReporte.distanciaKm(lat, lon, r.getLatitud(), r.getLongitud())))
                .filter(r -> r.distanciaKm() <= radio)
                .sorted(Comparator.comparingDouble(ReporteResumen::distanciaKm))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReporteResumen> mios(UsuarioAutenticado actor) {
        List<Reporte> propios = reportes.findByAutorIdOrderByCreadoEnDesc(actor.id());
        Set<Long> votados = votados(actor, propios);
        return propios.stream().map(r -> resumen(actor, r, votados, null)).toList();
    }

    @Transactional(readOnly = true)
    public ReporteDetalle detalle(UsuarioAutenticado actor, Long id) {
        Reporte r = reportes.conAutor(id).orElseThrow(() -> new NoEncontradoException("Reporte no encontrado"));
        boolean esMio = r.getAutor().getId().equals(actor.id());
        boolean votado = votos.existsByReporteIdAndUsuarioId(id, actor.id());
        List<HistorialItem> items = historial.findByReporteIdOrderByFechaAscIdAsc(id).stream()
                .map(c -> new HistorialItem(c.getEstadoAnterior(), c.getEstadoNuevo(), c.getComentario(),
                        c.getAutor().getNombre(), c.getFecha()))
                .toList();
        List<String> urls = fotos.findByReporteIdOrderById(id).stream().map(f -> urlFotos + f.getNombreArchivo()).toList();
        List<EstadoReporte> siguientes = actor.esModerador()
                ? r.getEstado().siguientes().stream().sorted().toList()
                : List.of();
        return new ReporteDetalle(r.getId(), r.getCategoria(), r.getDescripcion(), r.getLatitud(), r.getLongitud(),
                r.getDireccion(), r.getEstado(), r.getVotos(), votado, esMio,
                esMio && ReglasReporte.editable(r.getEstado()),
                !votado && ReglasReporte.puedeVotar(actor.id(), r.getAutor().getId(), r.getEstado()),
                r.getAutor().getNombre(), urls, r.getDuplicadoDe() == null ? null : r.getDuplicadoDe().getId(),
                r.getCreadoEn(), r.getActualizadoEn(), items, siguientes);
    }

    @Transactional
    public ReporteDetalle editar(UsuarioAutenticado actor, Long id, EditarReporteRequest req) {
        Reporte r = reportes.bloquear(id).orElseThrow(() -> new NoEncontradoException("Reporte no encontrado"));
        if (!r.getAutor().getId().equals(actor.id())) {
            throw new AccessDeniedException("Solo el autor puede editar el reporte");
        }
        if (!ReglasReporte.editable(r.getEstado())) {
            throw new ReglaNegocioException("REPORTE_RESUELTO", "Un reporte resuelto no se puede editar; puedes reabrirlo");
        }
        r.setCategoria(req.categoria());
        r.setDescripcion(req.descripcion().trim());
        r.setActualizadoEn(ahora());
        return detalle(actor, id);
    }

    @Transactional
    public ReporteDetalle votar(UsuarioAutenticado actor, Long id) {
        Reporte r = reportes.bloquear(id).orElseThrow(() -> new NoEncontradoException("Reporte no encontrado"));
        if (r.getAutor().getId().equals(actor.id())) {
            throw new ReglaNegocioException("VOTO_PROPIO", "No puedes votar tu propio reporte");
        }
        if (r.getEstado().esCerrado()) {
            throw new ReglaNegocioException("REPORTE_CERRADO", "El reporte ya está cerrado");
        }
        if (votos.existsByReporteIdAndUsuarioId(id, actor.id())) {
            throw new ConflictoException("YA_VOTASTE", "Ya votaste este reporte");
        }
        Voto v = new Voto();
        v.setReporte(r);
        v.setUsuario(usuarios.obtener(actor.id()));
        v.setCreadoEn(ahora());
        votos.save(v);
        r.setVotos(r.getVotos() + 1);
        return detalle(actor, id);
    }

    @Transactional
    public ReporteDetalle cambiarEstado(UsuarioAutenticado actor, Long id, EstadoReporte destino, String comentario) {
        if (!actor.esModerador()) {
            throw new AccessDeniedException("Solo el moderador cambia estados");
        }
        if (!ReglasReporte.comentarioValido(comentario)) {
            throw new ReglaNegocioException("COMENTARIO_REQUERIDO", "Cada cambio de estado exige un comentario");
        }
        Reporte r = reportes.bloquear(id).orElseThrow(() -> new NoEncontradoException("Reporte no encontrado"));
        if (!r.getEstado().puedePasarA(destino)) {
            throw new ReglaNegocioException("TRANSICION_INVALIDA", "No se puede pasar de " + r.getEstado() + " a " + destino);
        }
        aplicarCambio(r, usuarios.obtener(actor.id()), destino, comentario.trim());
        return detalle(actor, id);
    }

    @Transactional
    public ReporteDetalle reabrir(UsuarioAutenticado actor, Long id, String comentario) {
        if (!ReglasReporte.comentarioValido(comentario)) {
            throw new ReglaNegocioException("COMENTARIO_REQUERIDO", "Para reabrir explica por qué");
        }
        Reporte r = reportes.bloquear(id).orElseThrow(() -> new NoEncontradoException("Reporte no encontrado"));
        if (!actor.esModerador() && !r.getAutor().getId().equals(actor.id())) {
            throw new AccessDeniedException("Solo el autor o el moderador pueden reabrir");
        }
        if (!r.getEstado().esCerrado()) {
            throw new ReglaNegocioException("REPORTE_ABIERTO", "El reporte no está cerrado");
        }
        aplicarCambio(r, usuarios.obtener(actor.id()), EstadoReporte.EN_REVISION, "Reabierto: " + comentario.trim());
        return detalle(actor, id);
    }

    @Transactional
    public ReporteDetalle marcarDuplicado(UsuarioAutenticado actor, Long id, Long originalId, String comentario) {
        if (!actor.esModerador()) {
            throw new AccessDeniedException("Solo el moderador marca duplicados");
        }
        if (id.equals(originalId)) {
            throw new ReglaNegocioException("DUPLICADO_INVALIDO", "Un reporte no puede ser duplicado de sí mismo");
        }
        if (!ReglasReporte.comentarioValido(comentario)) {
            throw new ReglaNegocioException("COMENTARIO_REQUERIDO", "Cada cambio de estado exige un comentario");
        }
        Reporte r = reportes.bloquear(id).orElseThrow(() -> new NoEncontradoException("Reporte no encontrado"));
        Reporte original = reportes.findById(originalId)
                .orElseThrow(() -> new NoEncontradoException("Reporte original no encontrado"));
        if (r.getEstado().esCerrado()) {
            throw new ReglaNegocioException("REPORTE_CERRADO", "El reporte ya está cerrado");
        }
        r.setDuplicadoDe(original);
        aplicarCambio(r, usuarios.obtener(actor.id()), EstadoReporte.RECHAZADO,
                "Duplicado del reporte #" + originalId + ". " + comentario.trim());
        return detalle(actor, id);
    }

    private void aplicarCambio(Reporte r, Usuario autor, EstadoReporte destino, String comentario) {
        EstadoReporte anterior = r.getEstado();
        r.setEstado(destino);
        r.setActualizadoEn(ahora());
        registrarCambio(r, autor, anterior, destino, comentario);
        if (!r.getAutor().getId().equals(autor.getId())) {
            Notificacion n = new Notificacion();
            n.setUsuario(r.getAutor());
            n.setReporte(r);
            n.setMensaje("Tu reporte #" + r.getId() + " pasó a " + destino.etiqueta()
                    + ": " + recortar(comentario, 200));
            n.setFecha(ahora());
            notificaciones.save(n);
        }
    }

    private void registrarCambio(Reporte r, Usuario autor, EstadoReporte anterior, EstadoReporte nuevo, String comentario) {
        CambioEstado c = new CambioEstado();
        c.setReporte(r);
        c.setAutor(autor);
        c.setEstadoAnterior(anterior);
        c.setEstadoNuevo(nuevo);
        c.setComentario(comentario);
        c.setFecha(ahora());
        historial.save(c);
    }

    private Set<Long> votados(UsuarioAutenticado actor, List<Reporte> lista) {
        if (lista.isEmpty()) {
            return Set.of();
        }
        return new HashSet<>(votos.votadosPor(actor.id(), lista.stream().map(Reporte::getId).toList()));
    }

    private ReporteResumen resumen(UsuarioAutenticado actor, Reporte r, Set<Long> votados, Double distancia) {
        String foto = fotos.findFirstByReporteIdOrderById(r.getId()).map(f -> urlFotos + f.getNombreArchivo()).orElse(null);
        return new ReporteResumen(r.getId(), r.getCategoria(), r.getDescripcion(), r.getLatitud(), r.getLongitud(),
                r.getEstado(), r.getVotos(), votados.contains(r.getId()), r.getAutor().getId().equals(actor.id()),
                foto, r.getCreadoEn(), distancia == null ? null : Math.round(distancia * 100) / 100.0);
    }

    private static String recortar(String texto, int max) {
        return texto.length() <= max ? texto : texto.substring(0, max - 1) + "…";
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj);
    }
}
