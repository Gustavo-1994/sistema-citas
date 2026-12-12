package co.portafolio.citas.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public final class ReglasAgenda {

    private ReglasAgenda() {
    }

    public static boolean seCruzan(Intervalo a, Intervalo b) {
        return a.inicio().isBefore(b.fin()) && a.fin().isAfter(b.inicio());
    }

    public static boolean cruzaConAlguno(Intervalo candidato, List<Intervalo> ocupados) {
        return ocupados.stream().anyMatch(o -> seCruzan(candidato, o));
    }

    public static boolean dentroDeHorario(Intervalo cita, List<FranjaHoraria> franjasDelDia) {
        if (!cita.inicio().toLocalDate().equals(cita.fin().toLocalDate())) {
            return false;
        }
        LocalTime ini = cita.inicio().toLocalTime();
        LocalTime fin = cita.fin().toLocalTime();
        return franjasDelDia.stream()
                .anyMatch(f -> !ini.isBefore(f.inicio()) && !fin.isAfter(f.fin()) && ini.isBefore(f.fin()));
    }

    public static boolean cumpleAnticipacion(LocalDateTime ahora, LocalDateTime inicio, int horasMinimas) {
        return !inicio.isBefore(ahora.plusHours(horasMinimas));
    }

    public static boolean cancelacionEsTardia(LocalDateTime ahora, LocalDateTime inicio, int horasGratis) {
        return ahora.isAfter(inicio.minusHours(horasGratis));
    }

    public static boolean debeMarcarse(int inasistencias, int limite) {
        return inasistencias >= limite;
    }

    public static List<LocalDateTime> franjasDisponibles(
            LocalDate fecha,
            int duracionMinutos,
            int pasoMinutos,
            List<FranjaHoraria> horarioDelDia,
            List<Intervalo> ocupados,
            LocalDateTime ahora,
            int anticipacionHoras) {

        if (duracionMinutos <= 0 || pasoMinutos <= 0) {
            throw new IllegalArgumentException("La duración y el paso deben ser positivos");
        }
        List<LocalDateTime> libres = new ArrayList<>();
        List<FranjaHoraria> ordenadas = horarioDelDia.stream()
                .sorted((a, b) -> a.inicio().compareTo(b.inicio()))
                .toList();

        for (FranjaHoraria franja : ordenadas) {
            LocalDateTime cursor = fecha.atTime(franja.inicio());
            LocalDateTime limite = fecha.atTime(franja.fin());
            while (!cursor.plusMinutes(duracionMinutos).isAfter(limite)
                    && cursor.toLocalDate().equals(fecha)) {
                Intervalo candidato = new Intervalo(cursor, cursor.plusMinutes(duracionMinutos));
                if (cumpleAnticipacion(ahora, cursor, anticipacionHoras) && !cruzaConAlguno(candidato, ocupados)) {
                    libres.add(cursor);
                }
                cursor = cursor.plusMinutes(pasoMinutos);
            }
        }
        return libres;
    }
}
