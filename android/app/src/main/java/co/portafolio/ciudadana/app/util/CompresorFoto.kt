package co.portafolio.ciudadana.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import co.portafolio.ciudadana.app.datos.ProcesadorFoto
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CompresorFoto(private val context: Context) : ProcesadorFoto {

    override suspend fun preparar(origen: String): File = withContext(Dispatchers.IO) {
        val uri = Uri.parse(origen)
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        abrir(uri).use { BitmapFactory.decodeStream(it, null, limites) }
        val opciones = BitmapFactory.Options().apply {
            inSampleSize = Dimensiones.factorMuestreo(limites.outWidth, limites.outHeight)
        }
        val decodificada = abrir(uri).use { BitmapFactory.decodeStream(it, null, opciones) }
            ?: error("No se pudo leer la imagen")
        val rotada = rotar(decodificada, grados(uri))
        val (ancho, alto) = Dimensiones.escalar(rotada.width, rotada.height)
        val final = if (ancho == rotada.width) rotada else Bitmap.createScaledBitmap(rotada, ancho, alto, true)

        val destino = File(context.cacheDir, "reporte_${UUID.randomUUID()}.jpg")
        destino.outputStream().use { final.compress(Bitmap.CompressFormat.JPEG, CALIDAD_JPEG, it) }
        destino
    }

    private fun abrir(uri: Uri) = context.contentResolver.openInputStream(uri) ?: error("No se pudo abrir la imagen")

    private fun grados(uri: Uri): Int = abrir(uri).use {
        when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    }

    private fun rotar(bitmap: Bitmap, grados: Int): Bitmap {
        if (grados == 0) return bitmap
        val matriz = Matrix().apply { postRotate(grados.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matriz, true)
    }

    private companion object {
        const val CALIDAD_JPEG = 80
    }
}
