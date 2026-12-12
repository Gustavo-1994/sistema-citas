package co.portafolio.citas.domain;

import java.time.LocalTime;

public record FranjaHoraria(LocalTime inicio, LocalTime fin) {

    public FranjaHoraria {
        if (inicio == null || fin == null || !fin.isAfter(inicio)) {
            throw new IllegalArgumentException("La franja debe terminar después de iniciar");
        }
    }
}
