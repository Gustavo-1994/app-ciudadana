package co.portafolio.ciudadana.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.portafolio.ciudadana.config.AppProperties;
import co.portafolio.ciudadana.domain.Categoria;
import co.portafolio.ciudadana.domain.EstadoReporte;
import co.portafolio.ciudadana.domain.Notificacion;
import co.portafolio.ciudadana.domain.Reporte;
import co.portafolio.ciudadana.domain.Rol;
import co.portafolio.ciudadana.domain.Usuario;
import co.portafolio.ciudadana.domain.Voto;
import co.portafolio.ciudadana.repository.CambioEstadoRepository;
import co.portafolio.ciudadana.repository.FotoRepository;
import co.portafolio.ciudadana.repository.NotificacionRepository;
import co.portafolio.ciudadana.repository.ReporteRepository;
import co.portafolio.ciudadana.repository.VotoRepository;
import co.portafolio.ciudadana.security.UsuarioAutenticado;
import co.portafolio.ciudadana.web.dto.ReporteDtos.EditarReporteRequest;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReporteServiceTest {

    private static final UsuarioAutenticado AUTORA = new UsuarioAutenticado(1L, "a@t.co", Rol.CIUDADANO);
    private static final UsuarioAutenticado VECINO = new UsuarioAutenticado(2L, "v@t.co", Rol.CIUDADANO);
    private static final UsuarioAutenticado MODERADOR = new UsuarioAutenticado(9L, "m@t.co", Rol.MODERADOR);

    @Mock ReporteRepository reportes;
    @Mock FotoRepository fotos;
    @Mock VotoRepository votos;
    @Mock CambioEstadoRepository historial;
    @Mock NotificacionRepository notificaciones;
    @Mock UsuarioService usuarios;
    @Mock FotoAlmacen almacen;

    private ReporteService servicio;
    private Reporte reporte;
    private Usuario autora;

    @BeforeEach
    void preparar() {
        AppProperties props = new AppProperties("America/Bogota", new AppProperties.Jwt("x".repeat(32), 60),
                new AppProperties.Fotos("target/f", "/api/fotos/"), null);
        servicio = new ReporteService(reportes, fotos, votos, historial, notificaciones, usuarios, almacen,
                Clock.systemDefaultZone(), props);
        autora = usuario(1L, "Ana");
        reporte = new Reporte();
        reporte.setId(10L);
        reporte.setAutor(autora);
        reporte.setCategoria(Categoria.HUECO);
        reporte.setDescripcion("Hueco grande en la vía");
        reporte.setLatitud(1.21);
        reporte.setLongitud(-77.28);
        reporte.setEstado(EstadoReporte.RECIBIDO);
        reporte.setCreadoEn(LocalDateTime.now());
        reporte.setActualizadoEn(LocalDateTime.now());
        when(reportes.bloquear(10L)).thenReturn(Optional.of(reporte));
        when(reportes.conAutor(10L)).thenReturn(Optional.of(reporte));
        when(usuarios.obtener(anyLong())).thenAnswer(i -> usuario(i.getArgument(0), "U"));
    }

    private static Usuario usuario(Long id, String nombre) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNombre(nombre);
        return u;
    }

    @Test
    void votoSumaUno() {
        servicio.votar(VECINO, 10L);
        assertThat(reporte.getVotos()).isEqualTo(1);
        verify(votos).save(any(Voto.class));
    }

    @Test
    void unUsuarioVotaUnaSolaVez() {
        when(votos.existsByReporteIdAndUsuarioId(10L, 2L)).thenReturn(true);
        assertThatThrownBy(() -> servicio.votar(VECINO, 10L)).hasFieldOrPropertyWithValue("codigo", "YA_VOTASTE");
        assertThat(reporte.getVotos()).isZero();
    }

    @Test
    void laAutoraNoVotaSuReporte() {
        assertThatThrownBy(() -> servicio.votar(AUTORA, 10L)).hasFieldOrPropertyWithValue("codigo", "VOTO_PROPIO");
    }

    @Test
    void noSeVotaUnReporteResuelto() {
        reporte.setEstado(EstadoReporte.RESUELTO);
        assertThatThrownBy(() -> servicio.votar(VECINO, 10L)).hasFieldOrPropertyWithValue("codigo", "REPORTE_CERRADO");
    }

    @Test
    void soloElModeradorCambiaEstados() {
        assertThatThrownBy(() -> servicio.cambiarEstado(AUTORA, 10L, EstadoReporte.EN_REVISION, "Lo reviso yo"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void cambioDeEstadoExigeComentario() {
        assertThatThrownBy(() -> servicio.cambiarEstado(MODERADOR, 10L, EstadoReporte.EN_REVISION, "  "))
                .hasFieldOrPropertyWithValue("codigo", "COMENTARIO_REQUERIDO");
        assertThat(reporte.getEstado()).isEqualTo(EstadoReporte.RECIBIDO);
    }

    @Test
    void transicionInvalidaSeRechaza() {
        assertThatThrownBy(() -> servicio.cambiarEstado(MODERADOR, 10L, EstadoReporte.RESUELTO, "Ya quedó"))
                .hasFieldOrPropertyWithValue("codigo", "TRANSICION_INVALIDA");
    }

    @Test
    void cambioValidoRegistraHistorialYNotificaALaAutora() {
        servicio.cambiarEstado(MODERADOR, 10L, EstadoReporte.EN_REVISION, "Cuadrilla asignada");

        assertThat(reporte.getEstado()).isEqualTo(EstadoReporte.EN_REVISION);
        ArgumentCaptor<Notificacion> n = ArgumentCaptor.forClass(Notificacion.class);
        verify(notificaciones).save(n.capture());
        assertThat(n.getValue().getUsuario()).isSameAs(autora);
        assertThat(n.getValue().getMensaje()).contains("#10").contains("en revisión").contains("Cuadrilla asignada");
        verify(historial).save(any());
    }

    @Test
    void reporteResueltoNoSeEdita() {
        reporte.setEstado(EstadoReporte.RESUELTO);
        assertThatThrownBy(() -> servicio.editar(AUTORA, 10L, new EditarReporteRequest(Categoria.BASURA, "Otra descripción larga")))
                .hasFieldOrPropertyWithValue("codigo", "REPORTE_RESUELTO");
    }

    @Test
    void soloLaAutoraEdita() {
        assertThatThrownBy(() -> servicio.editar(VECINO, 10L, new EditarReporteRequest(Categoria.BASURA, "Otra descripción larga")))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void reabrirExigeComentarioYReporteCerrado() {
        assertThatThrownBy(() -> servicio.reabrir(AUTORA, 10L, "Sigue igual"))
                .hasFieldOrPropertyWithValue("codigo", "REPORTE_ABIERTO");
        reporte.setEstado(EstadoReporte.RESUELTO);
        assertThatThrownBy(() -> servicio.reabrir(AUTORA, 10L, "no"))
                .hasFieldOrPropertyWithValue("codigo", "COMENTARIO_REQUERIDO");
        servicio.reabrir(AUTORA, 10L, "El hueco volvió a abrirse");
        assertThat(reporte.getEstado()).isEqualTo(EstadoReporte.EN_REVISION);
        verify(notificaciones, never()).save(any());
    }

    @Test
    void vecinoNoReabreReportesAjenos() {
        reporte.setEstado(EstadoReporte.RESUELTO);
        assertThatThrownBy(() -> servicio.reabrir(VECINO, 10L, "Sigue igual"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void marcarDuplicadoRechazaYEnlaza() {
        Reporte original = new Reporte();
        original.setId(3L);
        when(reportes.findById(3L)).thenReturn(Optional.of(original));
        servicio.marcarDuplicado(MODERADOR, 10L, 3L, "Mismo hueco");
        assertThat(reporte.getEstado()).isEqualTo(EstadoReporte.RECHAZADO);
        assertThat(reporte.getDuplicadoDe()).isSameAs(original);
        assertThatThrownBy(() -> servicio.marcarDuplicado(MODERADOR, 10L, 10L, "Mismo hueco"))
                .hasFieldOrPropertyWithValue("codigo", "DUPLICADO_INVALIDO");
    }
}
