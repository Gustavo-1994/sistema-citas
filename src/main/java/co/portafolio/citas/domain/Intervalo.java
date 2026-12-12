package co.portafolio.citas.domain;

import java.time.LocalDateTime;

public record Intervalo(LocalDateTime inicio, LocalDateTime fin) {

    public Intervalo {
        if (inicio == null || fin == null || !fin.isAfter(inicio)) {
            throw new IllegalArgumentException("El intervalo debe terminar después de iniciar");
        }
    }
}
