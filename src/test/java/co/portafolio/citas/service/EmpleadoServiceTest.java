package co.portafolio.citas.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.portafolio.citas.web.dto.CatalogoDtos.FranjaRequest;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class EmpleadoServiceTest {

    private static FranjaRequest f(DayOfWeek d, String ini, String fin) {
        return new FranjaRequest(d, LocalTime.parse(ini), LocalTime.parse(fin));
    }

    @Test
    void franjasConPausaSonValidas() {
        assertThatCode(() -> EmpleadoService.validarFranjas(List.of(
                f(DayOfWeek.MONDAY, "08:00", "12:00"),
                f(DayOfWeek.MONDAY, "12:00", "13:00"),
                f(DayOfWeek.MONDAY, "14:00", "18:00"),
                f(DayOfWeek.TUESDAY, "08:00", "12:00")))).doesNotThrowAnyException();
    }

    @Test
    void franjasQueSeCruzanElMismoDiaSeRechazan() {
        assertThatThrownBy(() -> EmpleadoService.validarFranjas(List.of(
                f(DayOfWeek.MONDAY, "08:00", "12:00"),
                f(DayOfWeek.MONDAY, "11:00", "13:00"))))
                .hasFieldOrPropertyWithValue("codigo", "FRANJAS_CRUZADAS");
    }

    @Test
    void franjaInvertidaSeRechaza() {
        assertThatThrownBy(() -> EmpleadoService.validarFranjas(List.of(f(DayOfWeek.MONDAY, "12:00", "08:00"))))
                .hasFieldOrPropertyWithValue("codigo", "FRANJA_INVALIDA");
    }
}
