package co.portafolio.ciudadana.web;

import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FlujoReportesIntegracionTest {

    private static final AtomicInteger SECUENCIA = new AtomicInteger();
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F', 0};
    private static final double LAT = 1.2136;
    private static final double LNG = -77.2811;

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private ResultActions enviar(MockHttpServletRequestBuilder req, String token, Object cuerpo) throws Exception {
        if (token != null) {
            req.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (cuerpo != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo));
        }
        return mvc.perform(req);
    }

    private JsonNode leer(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private String ciudadano() throws Exception {
        int n = SECUENCIA.incrementAndGet();
        return leer(enviar(post("/api/auth/registro"), null,
                Map.of("nombre", "Vecina " + n, "email", "vecina" + n + "@test.co", "password", "Clave12345"))
                .andExpect(status().isCreated())).get("token").asText();
    }

    private String moderador() throws Exception {
        return leer(enviar(post("/api/auth/login"), null, Map.of("email", "moderador@test.co", "password", "Moderador123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("MODERADOR"))).get("token").asText();
    }

    private ResultActions crearReporte(String token, Map<String, Object> datos, byte[] foto) throws Exception {
        var req = multipart("/api/reportes")
                .file(new MockMultipartFile("datos", "", MediaType.APPLICATION_JSON_VALUE, json.writeValueAsBytes(datos)));
        if (foto != null) {
            req.file(new MockMultipartFile("foto", "foto.jpg", MediaType.IMAGE_JPEG_VALUE, foto));
        }
        req.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        return mvc.perform(req);
    }

    private Map<String, Object> datos(double lat, double lng) {
        return Map.of("categoria", "HUECO", "descripcion", "Hueco profundo frente al colegio", "latitud", lat, "longitud", lng);
    }

    private long reporteNuevo(String token) throws Exception {
        return leer(crearReporte(token, datos(LAT, LNG), JPEG).andExpect(status().isCreated())).get("id").asLong();
    }

    @Test
    void crearReporteConFotoYUbicacion() throws Exception {
        String ana = ciudadano();
        JsonNode r = leer(crearReporte(ana, datos(LAT, LNG), JPEG)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("RECIBIDO"))
                .andExpect(jsonPath("$.esMio").value(true))
                .andExpect(jsonPath("$.editable").value(true))
                .andExpect(jsonPath("$.puedeVotar").value(false))
                .andExpect(jsonPath("$.fotos", hasSize(1)))
                .andExpect(jsonPath("$.fotos[0]", startsWith("/api/fotos/")))
                .andExpect(jsonPath("$.historial", hasSize(1))));

        mvc.perform(get(r.get("fotos").get(0).asText()))
                .andExpect(status().isOk())
                .andExpect(content().bytes(JPEG));
    }

    @Test
    void reporteSinFotoOSinUbicacionNoSeEnvia() throws Exception {
        String ana = ciudadano();
        crearReporte(ana, datos(LAT, LNG), null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("FOTO_REQUERIDA"));
        crearReporte(ana, Map.of("categoria", "HUECO", "descripcion", "Hueco profundo frente al colegio"), JPEG)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.latitud").exists());
        crearReporte(ana, datos(0, 0), JPEG)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("UBICACION_REQUERIDA"));
        crearReporte(ana, datos(LAT, LNG), "no soy una imagen".getBytes())
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("FOTO_INVALIDA"));
    }

    @Test
    void cercanosFiltraPorDistanciaYCategoria() throws Exception {
        String ana = ciudadano();
        long cerca = reporteNuevo(ana);
        crearReporte(ana, datos(LAT + 0.3, LNG), JPEG).andExpect(status().isCreated());

        enviar(get("/api/reportes?lat=" + LAT + "&lng=" + LNG + "&radioKm=1"), ciudadano(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + cerca + ")].distanciaKm", hasItem(closeTo(0.0, 0.01))))
                .andExpect(jsonPath("$[?(@.distanciaKm > 1)]", hasSize(0)));
        enviar(get("/api/reportes?lat=" + LAT + "&lng=" + LNG + "&radioKm=1&categoria=LUMINARIA"), ana, null)
                .andExpect(jsonPath("$[?(@.id == " + cerca + ")]", hasSize(0)));
    }

    @Test
    void votoUnicoPorUsuarioYNuncaElPropio() throws Exception {
        String ana = ciudadano();
        String luis = ciudadano();
        long id = reporteNuevo(ana);

        enviar(post("/api/reportes/" + id + "/votos"), luis, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.votos").value(1))
                .andExpect(jsonPath("$.votadoPorMi").value(true))
                .andExpect(jsonPath("$.puedeVotar").value(false));
        enviar(post("/api/reportes/" + id + "/votos"), luis, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("YA_VOTASTE"));
        enviar(post("/api/reportes/" + id + "/votos"), ana, null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("VOTO_PROPIO"));
    }

    @Test
    void cicloDeEstadosConHistorialNotificacionesYReapertura() throws Exception {
        String ana = ciudadano();
        String mod = moderador();
        long id = reporteNuevo(ana);

        enviar(post("/api/reportes/" + id + "/estado"), ana, Map.of("estado", "EN_REVISION", "comentario", "Lo reviso"))
                .andExpect(status().isForbidden());
        enviar(post("/api/reportes/" + id + "/estado"), mod, Map.of("estado", "EN_REVISION", "comentario", ""))
                .andExpect(status().isBadRequest());
        enviar(post("/api/reportes/" + id + "/estado"), mod, Map.of("estado", "RESUELTO", "comentario", "Saltando pasos"))
                .andExpect(jsonPath("$.codigo").value("TRANSICION_INVALIDA"));

        for (String[] paso : new String[][] {
            {"EN_REVISION", "Inspector asignado"}, {"EN_PROCESO", "Cuadrilla en camino"}, {"RESUELTO", "Hueco tapado"}}) {
            enviar(post("/api/reportes/" + id + "/estado"), mod, Map.of("estado", paso[0], "comentario", paso[1]))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.estado").value(paso[0]));
        }

        enviar(post("/api/notificaciones/pendientes"), ana, null).andExpect(jsonPath("$", hasSize(3)));
        enviar(post("/api/notificaciones/pendientes"), ana, null).andExpect(jsonPath("$", hasSize(0)));

        enviar(put("/api/reportes/" + id), ana, Map.of("categoria", "HUECO", "descripcion", "Quiero cambiar el texto"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("REPORTE_RESUELTO"));
        enviar(post("/api/reportes/" + id + "/reabrir"), ana, Map.of("comentario", "Se volvió a hundir"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_REVISION"))
                .andExpect(jsonPath("$.historial", hasSize(5)))
                .andExpect(jsonPath("$.historial[4].comentario").value("Reabierto: Se volvió a hundir"));
    }

    @Test
    void moderadorMarcaDuplicado() throws Exception {
        String ana = ciudadano();
        long original = reporteNuevo(ana);
        long copia = reporteNuevo(ciudadano());
        enviar(post("/api/reportes/" + copia + "/duplicado"), moderador(),
                Map.of("reporteOriginalId", original, "comentario", "Mismo hueco, votar el original"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECHAZADO"))
                .andExpect(jsonPath("$.duplicadoDeId").value(original));
    }

    @Test
    void seguridad() throws Exception {
        enviar(get("/api/reportes/mios"), null, null).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/fotos/no-es-una-foto.txt")).andExpect(status().isNotFound());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }
}
