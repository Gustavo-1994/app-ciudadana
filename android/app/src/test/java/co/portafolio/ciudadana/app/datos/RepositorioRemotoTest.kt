package co.portafolio.ciudadana.app.datos

import co.portafolio.ciudadana.app.datos.remoto.CiudadanaApi
import co.portafolio.ciudadana.app.datos.remoto.RepositorioReportesRemoto
import co.portafolio.ciudadana.app.datos.remoto.jsonApi
import co.portafolio.ciudadana.app.dominio.Categoria
import co.portafolio.ciudadana.app.dominio.EstadoReporte
import co.portafolio.ciudadana.app.dominio.Resultado
import co.portafolio.ciudadana.app.dominio.Ubicacion
import java.io.File
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class RepositorioRemotoTest {

    private val servidor = MockWebServer()
    private lateinit var repo: RepositorioReportesRemoto

    @Before
    fun iniciar() {
        servidor.start()
        val api = Retrofit.Builder()
            .baseUrl(servidor.url("/"))
            .client(OkHttpClient.Builder().retryOnConnectionFailure(false).build())
            .addConverterFactory(jsonApi.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(CiudadanaApi::class.java)
        repo = RepositorioReportesRemoto(api)
    }

    @After
    fun detener() = servidor.shutdown()

    private val detalleJson = """
        {"id":5,"categoria":"HUECO","descripcion":"Hueco grande","latitud":1.2,"longitud":-77.2,"estado":"RECIBIDO",
         "votos":0,"votadoPorMi":false,"esMio":true,"editable":true,"puedeVotar":false,"autor":"Ana",
         "fotos":["/api/fotos/a.jpg"],"creadoEn":"2026-11-19T10:00:00.123","actualizadoEn":"2026-11-19T10:00:00.123",
         "historial":[{"estadoAnterior":null,"estadoNuevo":"RECIBIDO","comentario":"Reporte creado","autor":"Ana","fecha":"2026-11-19T10:00:00"}],
         "estadosSiguientes":[],"campoNuevoQueLaAppNoConoce":1}
    """.trimIndent()

    @Test
    fun crearEnviaMultipartConDatosYFoto() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(201).setBody(detalleJson))
        val foto = File.createTempFile("foto", ".jpg").apply { writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())) }

        val r = repo.crear(NuevoReporte(Categoria.HUECO, "  Hueco grande  ", Ubicacion(1.2, -77.2)), foto)

        assertEquals(5L, (r as Resultado.Exito).valor.id)
        val peticion = servidor.takeRequest()
        assertEquals("/api/reportes", peticion.path)
        val cuerpo = peticion.body.readUtf8()
        assertTrue(peticion.getHeader("Content-Type")!!.startsWith("multipart/form-data"))
        assertTrue(cuerpo.contains("name=\"datos\""))
        assertTrue(cuerpo.contains("\"descripcion\":\"Hueco grande\""))
        assertTrue(cuerpo.contains("name=\"foto\""))
    }

    @Test
    fun cercanosEnviaFiltrosComoParametros() = runTest {
        servidor.enqueue(MockResponse().setBody("[]"))
        repo.cercanos(Ubicacion(1.2, -77.2), 2.0, Categoria.LUMINARIA, null)
        val ruta = servidor.takeRequest().requestUrl!!
        assertEquals("1.2", ruta.queryParameter("lat"))
        assertEquals("LUMINARIA", ruta.queryParameter("categoria"))
        assertEquals(null, ruta.queryParameter("estado"))
    }

    @Test
    fun errorDeNegocioLlegaConSuMensajeYCodigo() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(409).setBody("""{"detail":"Ya votaste este reporte","codigo":"YA_VOTASTE"}"""))
        val r = repo.votar(5) as Resultado.Fallo
        assertEquals("Ya votaste este reporte", r.mensaje)
        assertEquals("YA_VOTASTE", r.codigo)
    }

    @Test
    fun errorSinCuerpoUsaMensajeGenerico() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(503))
        val r = repo.cambiarEstado(5, EstadoReporte.EN_REVISION, "Revisando") as Resultado.Fallo
        assertTrue(r.mensaje.contains("servidor"))
    }

    @Test
    fun sinConexionSeIndica() = runTest {
        servidor.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        val r = repo.mios() as Resultado.Fallo
        assertTrue(r.sinConexion)
    }
}
