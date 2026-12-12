package co.portafolio.citas.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ReglasAgendaTest {

    private static final LocalDate DIA = LocalDate.of(2026, 11, 23);
    private static final List<FranjaHoraria> HORARIO = List.of(
            new FranjaHoraria(LocalTime.of(8, 0), LocalTime.of(12, 0)),
            new FranjaHoraria(LocalTime.of(14, 0), LocalTime.of(18, 0)));

    private static LocalDateTime t(String hhmm) {
        return DIA.atTime(LocalTime.parse(hhmm));
    }

    private static Intervalo iv(String ini, String fin) {
        return new Intervalo(t(ini), t(fin));
    }

    @Nested
    @DisplayName("Cruce de citas")
    class Cruces {

        @ParameterizedTest(name = "{0}-{1} contra 09:00-10:00 → {2}")
        @CsvSource({
            "10:00, 11:00, false",
            "08:00, 09:00, false",
            "09:59, 10:30, true",
            "08:30, 09:01, true",
            "09:15, 09:45, true",
            "08:00, 11:00, true",
            "09:00, 10:00, true"
        })
        void detectaCrucesEnLimites(String ini, String fin, boolean esperado) {
            assertThat(ReglasAgenda.seCruzan(iv("09:00", "10:00"), iv(ini, fin))).isEqualTo(esperado);
        }

        @Test
        void cruzaConAlgunoRevisaTodaLaLista() {
            List<Intervalo> ocupados = List.of(iv("08:00", "09:00"), iv("10:00", "11:00"));
            assertThat(ReglasAgenda.cruzaConAlguno(iv("09:00", "10:00"), ocupados)).isFalse();
            assertThat(ReglasAgenda.cruzaConAlguno(iv("09:30", "10:30"), ocupados)).isTrue();
        }
    }

    @Nested
    @DisplayName("Horario laboral")
    class HorarioLaboral {

        @ParameterizedTest(name = "{0}-{1} → {2}")
        @CsvSource({
            "08:00, 08:30, true",
            "17:00, 18:00, true",
            "11:30, 12:00, true",
            "18:00, 18:30, false",
            "07:59, 08:30, false",
            "11:30, 12:30, false",
            "12:00, 12:30, false",
            "13:30, 14:30, false",
            "14:00, 14:45, true"
        })
        void validaQueLaCitaQuepaEnUnaFranja(String ini, String fin, boolean esperado) {
            assertThat(ReglasAgenda.dentroDeHorario(iv(ini, fin), HORARIO)).isEqualTo(esperado);
        }

        @Test
        void sinHorarioNoSeAtiende() {
            assertThat(ReglasAgenda.dentroDeHorario(iv("09:00", "10:00"), List.of())).isFalse();
        }

        @Test
        void citaQuePasaMedianocheNoCabe() {
            var nocturna = List.of(new FranjaHoraria(LocalTime.of(20, 0), LocalTime.of(23, 59)));
            var cita = new Intervalo(t("23:30"), DIA.plusDays(1).atTime(0, 30));
            assertThat(ReglasAgenda.dentroDeHorario(cita, nocturna)).isFalse();
        }
    }

    @Nested
    @DisplayName("Anticipación y cancelación")
    class Tiempos {

        @Test
        void anticipacionExactaEsValida() {
            assertThat(ReglasAgenda.cumpleAnticipacion(t("08:00"), t("10:00"), 2)).isTrue();
            assertThat(ReglasAgenda.cumpleAnticipacion(t("08:00"), t("09:59"), 2)).isFalse();
            assertThat(ReglasAgenda.cumpleAnticipacion(t("08:00"), t("08:00"), 0)).isTrue();
        }

        @Test
        void cancelacionGratisHastaExactamenteNHorasAntes() {
            assertThat(ReglasAgenda.cancelacionEsTardia(t("06:00"), t("10:00"), 4)).isFalse();
            assertThat(ReglasAgenda.cancelacionEsTardia(t("06:01"), t("10:00"), 4)).isTrue();
            assertThat(ReglasAgenda.cancelacionEsTardia(t("05:59"), t("10:00"), 4)).isFalse();
        }

        @Test
        void clienteSeMarcaAlLlegarAlLimite() {
            assertThat(ReglasAgenda.debeMarcarse(2, 3)).isFalse();
            assertThat(ReglasAgenda.debeMarcarse(3, 3)).isTrue();
            assertThat(ReglasAgenda.debeMarcarse(4, 3)).isTrue();
        }
    }

    @Nested
    @DisplayName("Franjas disponibles")
    class Disponibles {

        private final LocalDateTime ayer = DIA.minusDays(1).atTime(8, 0);

        @Test
        void respetaPausaCierreYCitasOcupadas() {
            var libres = ReglasAgenda.franjasDisponibles(DIA, 60, 30, HORARIO, List.of(iv("09:00", "10:00")), ayer, 2);
            assertThat(libres)
                    .contains(t("08:00"), t("10:00"), t("11:00"), t("14:00"), t("17:00"))
                    .doesNotContain(t("08:30"), t("09:00"), t("09:30"), t("11:30"), t("17:30"), t("12:00"));
        }

        @Test
        void filtraPorAnticipacion() {
            var libres = ReglasAgenda.franjasDisponibles(DIA, 60, 30, HORARIO, List.of(), t("13:00"), 2);
            assertThat(libres).first().isEqualTo(t("15:00"));
        }

        @Test
        void servicioMasLargoQueLaFranjaNoTieneCupos() {
            var corta = List.of(new FranjaHoraria(LocalTime.of(8, 0), LocalTime.of(9, 0)));
            assertThat(ReglasAgenda.franjasDisponibles(DIA, 90, 15, corta, List.of(), ayer, 0)).isEmpty();
        }

        @Test
        void rechazaParametrosInvalidos() {
            assertThatThrownBy(() -> ReglasAgenda.franjasDisponibles(DIA, 0, 15, HORARIO, List.of(), ayer, 0))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void intervaloVacioOInvertidoEsInvalido() {
        assertThatThrownBy(() -> iv("10:00", "10:00")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> iv("10:00", "09:00")).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "{0} → {1} = {2}")
    @CsvSource({
        "RESERVADA, CONFIRMADA, true",
        "RESERVADA, CANCELADA, true",
        "RESERVADA, NO_ASISTIO, true",
        "CONFIRMADA, ATENDIDA, true",
        "CONFIRMADA, RESERVADA, false",
        "CONFIRMADA, CONFIRMADA, false",
        "CANCELADA, CONFIRMADA, false",
        "ATENDIDA, NO_ASISTIO, false",
        "NO_ASISTIO, ATENDIDA, false"
    })
    void transicionesDeEstado(EstadoCita origen, EstadoCita destino, boolean permitido) {
        assertThat(origen.puedePasarA(destino)).isEqualTo(permitido);
    }
}
