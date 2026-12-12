package co.portafolio.ciudadana.app.dominio

object ValidadorReporte {

    const val DESCRIPCION_MINIMA = 10
    const val DESCRIPCION_MAXIMA = 500
    const val COMENTARIO_MINIMO = 5

    enum class Error(val mensaje: String) {
        SIN_CATEGORIA("Elige una categoría"),
        DESCRIPCION_CORTA("Describe el problema con al menos $DESCRIPCION_MINIMA caracteres"),
        DESCRIPCION_LARGA("La descripción admite máximo $DESCRIPCION_MAXIMA caracteres"),
        SIN_FOTO("Toma o elige una foto"),
        SIN_UBICACION("Activa la ubicación o marca el punto en el mapa"),
    }

    fun validar(categoria: Categoria?, descripcion: String, tieneFoto: Boolean, ubicacion: Ubicacion?): Set<Error> =
        buildSet {
            if (categoria == null) add(Error.SIN_CATEGORIA)
            val largo = descripcion.trim().length
            if (largo < DESCRIPCION_MINIMA) add(Error.DESCRIPCION_CORTA)
            if (largo > DESCRIPCION_MAXIMA) add(Error.DESCRIPCION_LARGA)
            if (!tieneFoto) add(Error.SIN_FOTO)
            if (ubicacion == null || !ubicacionValida(ubicacion)) add(Error.SIN_UBICACION)
        }

    fun ubicacionValida(u: Ubicacion): Boolean =
        u.latitud in -90.0..90.0 && u.longitud in -180.0..180.0 && !(u.latitud == 0.0 && u.longitud == 0.0)

    fun comentarioValido(comentario: String): Boolean = comentario.trim().length >= COMENTARIO_MINIMO
}
