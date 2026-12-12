package co.portafolio.ciudadana.domain;

import java.util.EnumSet;
import java.util.Set;

public enum EstadoReporte {
    RECIBIDO,
    EN_REVISION,
    EN_PROCESO,
    RESUELTO,
    RECHAZADO;

    public Set<EstadoReporte> siguientes() {
        return switch (this) {
            case RECIBIDO -> EnumSet.of(EN_REVISION, RECHAZADO);
            case EN_REVISION -> EnumSet.of(EN_PROCESO, RECHAZADO);
            case EN_PROCESO -> EnumSet.of(RESUELTO, EN_REVISION);
            case RESUELTO, RECHAZADO -> EnumSet.of(EN_REVISION);
        };
    }

    public boolean puedePasarA(EstadoReporte destino) {
        return siguientes().contains(destino);
    }

    public String etiqueta() {
        return switch (this) {
            case RECIBIDO -> "recibido";
            case EN_REVISION -> "en revisión";
            case EN_PROCESO -> "en proceso";
            case RESUELTO -> "resuelto";
            case RECHAZADO -> "rechazado";
        };
    }

    public boolean esCerrado() {
        return this == RESUELTO || this == RECHAZADO;
    }
}
