package co.portafolio.ciudadana.app

import android.content.Context
import co.portafolio.ciudadana.app.datos.AlmacenSesion
import co.portafolio.ciudadana.app.datos.ProcesadorFoto
import co.portafolio.ciudadana.app.datos.ProveedorUbicacion
import co.portafolio.ciudadana.app.datos.RepositorioReportes
import co.portafolio.ciudadana.app.datos.remoto.CiudadanaApi
import co.portafolio.ciudadana.app.datos.remoto.RepositorioReportesRemoto
import co.portafolio.ciudadana.app.datos.remoto.jsonApi
import co.portafolio.ciudadana.app.util.CompresorFoto
import co.portafolio.ciudadana.app.util.UbicacionGps
import java.util.concurrent.TimeUnit
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class ContenedorApp(context: Context) {

    val urlApi: String = BuildConfig.API_URL.let { if (it.endsWith("/")) it else "$it/" }

    val sesion: AlmacenSesion = AlmacenSesion(context) { api }

    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor { cadena ->
            val token = sesion.token
            val peticion = cadena.request().newBuilder().apply {
                if (token != null) header("Authorization", "Bearer $token")
            }.build()
            cadena.proceed(peticion).also { if (it.code == 401 && token != null) sesion.expirar() }
        }
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        })
        .build()

    val api: CiudadanaApi = Retrofit.Builder()
        .baseUrl(urlApi)
        .client(http)
        .addConverterFactory(jsonApi.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(CiudadanaApi::class.java)

    val reportes: RepositorioReportes = RepositorioReportesRemoto(api)
    val ubicacion: ProveedorUbicacion = UbicacionGps(context)
    val procesadorFoto: ProcesadorFoto = CompresorFoto(context)

    fun urlFoto(ruta: String): String = if (ruta.startsWith("http")) ruta else urlApi.trimEnd('/') + ruta
}
