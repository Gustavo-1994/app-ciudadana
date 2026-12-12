package co.portafolio.ciudadana.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import co.portafolio.ciudadana.service.FotoAlmacen;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ReglasReporteTest {

    @ParameterizedTest(name = "{0} → {1}: {2}")
    @CsvSource({
        "RECIBIDO, EN_REVISION, true", "RECIBIDO, RECHAZADO, true", "RECIBIDO, RESUELTO, false",
        "EN_REVISION, EN_PROCESO, true", "EN_PROCESO, RESUELTO, true", "EN_PROCESO, EN_REVISION, true",
        "RESUELTO, EN_REVISION, true", "RESUELTO, EN_PROCESO, false", "RECHAZADO, EN_REVISION, true",
        "RECHAZADO, RESUELTO, false", "EN_REVISION, EN_REVISION, false"
    })
    void transiciones(EstadoReporte desde, EstadoReporte hacia, boolean permitido) {
        assertThat(desde.puedePasarA(hacia)).isEqualTo(permitido);
    }

    @Test
    void soloElResueltoNoSeEdita() {
        assertThat(ReglasReporte.editable(EstadoReporte.RESUELTO)).isFalse();
        assertThat(ReglasReporte.editable(EstadoReporte.EN_PROCESO)).isTrue();
        assertThat(ReglasReporte.editable(EstadoReporte.RECIBIDO)).isTrue();
    }

    @Test
    void votos() {
        assertThat(ReglasReporte.puedeVotar(2L, 1L, EstadoReporte.RECIBIDO)).isTrue();
        assertThat(ReglasReporte.puedeVotar(1L, 1L, EstadoReporte.RECIBIDO)).isFalse();
        assertThat(ReglasReporte.puedeVotar(2L, 1L, EstadoReporte.RESUELTO)).isFalse();
        assertThat(ReglasReporte.puedeVotar(2L, 1L, EstadoReporte.RECHAZADO)).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "abcd", " ab  "})
    void comentarioInvalido(String comentario) {
        assertThat(ReglasReporte.comentarioValido(comentario)).isFalse();
    }

    @Test
    void comentarioValidoDesdeCincoCaracteres() {
        assertThat(ReglasReporte.comentarioValido("Listo")).isTrue();
    }

    @ParameterizedTest(name = "({0}, {1}) → {2}")
    @CsvSource({"1.2136, -77.2811, true", "90, 180, true", "-90, -180, true", "0, 0, false", "91, 0, false", "0, 181, false"})
    void ubicacion(double lat, double lon, boolean esperado) {
        assertThat(ReglasReporte.ubicacionValida(lat, lon)).isEqualTo(esperado);
    }

    @Test
    void ubicacionNulaEsInvalida() {
        assertThat(ReglasReporte.ubicacionValida(null, -77.0)).isFalse();
    }

    @Test
    void distanciaHaversine() {
        assertThat(ReglasReporte.distanciaKm(1.2148, -77.2786, 1.2145, -77.2809)).isCloseTo(0.26, within(0.03));
        assertThat(ReglasReporte.distanciaKm(1.2136, -77.2811, 0.8301, -77.6445)).isCloseTo(58.7, within(0.5));
        assertThat(ReglasReporte.distanciaKm(1, 1, 1, 1)).isZero();
    }

    @Test
    void cajaDelimitadoraContieneElRadio() {
        double[] caja = ReglasReporte.cajaDelimitadora(1.2136, -77.2811, 2);
        assertThat(ReglasReporte.distanciaKm(1.2136, -77.2811, caja[1], -77.2811)).isCloseTo(2.0, within(0.01));
        assertThat(ReglasReporte.distanciaKm(1.2136, -77.2811, 1.2136, caja[3])).isCloseTo(2.0, within(0.01));
    }

    @Test
    void firmaDeImagen() {
        assertThat(FotoAlmacen.tipoPorFirma(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00})).contains("image/jpeg");
        assertThat(FotoAlmacen.tipoPorFirma(new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A})).contains("image/png");
        assertThat(FotoAlmacen.tipoPorFirma("RIFF1234WEBPVP8 ".getBytes())).contains("image/webp");
        assertThat(FotoAlmacen.tipoPorFirma("no soy una imagen".getBytes())).isEmpty();
        assertThat(FotoAlmacen.tipoPorFirma(new byte[0])).isEmpty();
    }
}
