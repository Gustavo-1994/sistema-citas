package co.portafolio.citas.domain;

import java.util.EnumSet;
import java.util.Set;

public enum EstadoCita {
    RESERVADA,
    CONFIRMADA,
    ATENDIDA,
    CANCELADA,
    NO_ASISTIO;

    public static final Set<EstadoCita> OCUPAN_AGENDA = EnumSet.of(RESERVADA, CONFIRMADA, ATENDIDA, NO_ASISTIO);

    public boolean esFinal() {
        return this == ATENDIDA || this == CANCELADA || this == NO_ASISTIO;
    }

    public boolean puedePasarA(EstadoCita destino) {
        return switch (this) {
            case RESERVADA -> destino != RESERVADA;
            case CONFIRMADA -> destino != RESERVADA && destino != CONFIRMADA;
            case ATENDIDA, CANCELADA, NO_ASISTIO -> false;
        };
    }
}
