package co.portafolio.ciudadana.domain;

public final class ReglasReporte {

    public static final int COMENTARIO_MINIMO = 5;
    private static final double RADIO_TIERRA_KM = 6371.0088;

    private ReglasReporte() {
    }

    public static boolean ubicacionValida(Double latitud, Double longitud) {
        return latitud != null && longitud != null
                && latitud >= -90 && latitud <= 90 && longitud >= -180 && longitud <= 180
                && !(latitud == 0 && longitud == 0);
    }

    public static boolean comentarioValido(String comentario) {
        return comentario != null && comentario.trim().length() >= COMENTARIO_MINIMO;
    }

    public static boolean editable(EstadoReporte estado) {
        return estado != EstadoReporte.RESUELTO;
    }

    public static boolean puedeVotar(Long votanteId, Long autorId, EstadoReporte estado) {
        return !votanteId.equals(autorId) && !estado.esCerrado();
    }

    public static double distanciaKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * RADIO_TIERRA_KM * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }

    public static double[] cajaDelimitadora(double lat, double lon, double radioKm) {
        double dLat = Math.toDegrees(radioKm / RADIO_TIERRA_KM);
        double dLon = Math.toDegrees(radioKm / (RADIO_TIERRA_KM * Math.cos(Math.toRadians(lat))));
        return new double[] {lat - dLat, lat + dLat, lon - dLon, lon + dLon};
    }
}
