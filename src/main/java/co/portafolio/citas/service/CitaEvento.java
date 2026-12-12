package co.portafolio.citas.service;

import co.portafolio.citas.domain.TipoNotificacion;

public record CitaEvento(Long citaId, TipoNotificacion tipo) {
}
