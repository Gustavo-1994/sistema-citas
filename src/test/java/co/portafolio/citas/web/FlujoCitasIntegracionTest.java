package co.portafolio.citas.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.portafolio.citas.RelojMutable;
import co.portafolio.citas.domain.TipoNotificacion;
import co.portafolio.citas.repository.CitaRepository;
import co.portafolio.citas.repository.NotificacionRepository;
import co.portafolio.citas.service.RecordatorioService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(FlujoCitasIntegracionTest.Reloj.class)
class FlujoCitasIntegracionTest {

    static final LocalDateTime VIERNES_10 = LocalDateTime.of(2026, 11, 20, 10, 0);
    static final String LUNES = "2026-11-23";
    static final AtomicInteger SECUENCIA = new AtomicInteger();

    @TestConfiguration
    static class Reloj {
        @Bean
        @Primary
        RelojMutable relojMutable() {
            return new RelojMutable(VIERNES_10, ZoneId.of("America/Bogota"));
        }
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired RelojMutable reloj;
    @Autowired NotificacionRepository notificaciones;
    @Autowired CitaRepository citas;
    @Autowired RecordatorioService recordatorios;

    record Escenario(String slug, String tokenAdmin, long servicioId, long empleadoId) {
    }

    @BeforeEach
    void reiniciarReloj() {
        reloj.fijar(VIERNES_10);
    }

    private ResultActions enviar(MockHttpServletRequestBuilder req, String token, Object cuerpo) throws Exception {
        if (token != null) {
            req.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (cuerpo != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo));
        }
        return mvc.perform(req);
    }

    private JsonNode leer(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private Escenario negocioConAgenda() throws Exception {
        int n = SECUENCIA.incrementAndGet();
        String slug = "negocio-" + n;
        JsonNode reg = leer(enviar(post("/api/auth/registro"), null, Map.of(
                "nombreNegocio", "Barbería " + n, "slug", slug, "nombreAdmin", "Dueña",
                "email", "admin" + n + "@test.co", "password", "Clave12345"))
                .andExpect(status().isCreated()));
        String token = reg.get("token").asText();

        long servicioId = leer(enviar(post("/api/servicios"), token,
                Map.of("nombre", "Corte", "duracionMinutos", 30, "precio", 25000))
                .andExpect(status().isCreated())).get("id").asLong();

        long empleadoId = leer(enviar(post("/api/empleados"), token, Map.of(
                "nombre", "Ana", "servicioIds", new long[] {servicioId},
                "email", "ana" + n + "@test.co", "password", "Clave12345"))
                .andExpect(status().isCreated())).get("id").asLong();

        enviar(put("/api/empleados/" + empleadoId + "/horario"), token, Map.of("franjas", new Object[] {
            Map.of("dia", "MONDAY", "inicio", "08:00", "fin", "12:00"),
            Map.of("dia", "MONDAY", "inicio", "14:00", "fin", "18:00")}))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
        return new Escenario(slug, token, servicioId, empleadoId);
    }

    private ResultActions reservar(Escenario e, String inicio, String email) throws Exception {
        return enviar(post("/api/public/negocios/" + e.slug() + "/citas"), null, Map.of(
                "servicioId", e.servicioId(), "empleadoId", e.empleadoId(), "inicio", inicio,
                "nombre", "Cliente", "email", email, "telefono", "3001234567"));
    }

    @Test
    void registroDuplicadoYCredencialesInvalidas() throws Exception {
        Escenario e = negocioConAgenda();
        enviar(post("/api/auth/registro"), null, Map.of("nombreNegocio", "Otro", "slug", e.slug(),
                "nombreAdmin", "X", "email", "nuevo@test.co", "password", "Clave12345"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("SLUG_EN_USO"));
        enviar(post("/api/auth/login"), null, Map.of("email", "nadie@test.co", "password", "Clave12345"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void reservaPublicaEvitaCrucesYLiberaFranjaAlCancelar() throws Exception {
        Escenario e = negocioConAgenda();

        enviar(get("/api/public/negocios/" + e.slug()), null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicios", hasSize(1)))
                .andExpect(jsonPath("$.empleados[0].nombre").value("Ana"));

        String disp = "/api/public/negocios/" + e.slug() + "/disponibilidad?servicioId=" + e.servicioId() + "&fecha=" + LUNES;
        enviar(get(disp), null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.empleados[0].inicios", hasItem(startsWith("2026-11-23T08:00"))))
                .andExpect(jsonPath("$.empleados[0].inicios", hasItem(startsWith("2026-11-23T11:30"))))
                .andExpect(jsonPath("$.empleados[0].inicios", not(hasItem(startsWith("2026-11-23T12:00")))));

        JsonNode cita = leer(reservar(e, LUNES + "T09:00:00", "luis@test.co")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("RESERVADA"))
                .andExpect(jsonPath("$.fin", startsWith("2026-11-23T09:30"))));
        String token = cita.get("token").asText();

        reservar(e, LUNES + "T09:15:00", "otra@test.co")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CRUCE_DE_HORARIO"));
        reservar(e, LUNES + "T09:30:00", "otra@test.co").andExpect(status().isCreated());

        enviar(get(disp), null, null)
                .andExpect(jsonPath("$.empleados[0].inicios", not(hasItem(startsWith("2026-11-23T09:00")))))
                .andExpect(jsonPath("$.empleados[0].inicios", not(hasItem(startsWith("2026-11-23T08:45")))));

        Long citaId = citas.findByToken(token).orElseThrow().getId();
        assertThat(notificaciones.findByCitaIdOrderByEnviadaEn(citaId))
                .extracting(x -> x.getTipo()).containsExactly(TipoNotificacion.RESERVA);

        enviar(post("/api/public/citas/" + token + "/cancelar"), null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));
        enviar(get(disp), null, null)
                .andExpect(jsonPath("$.empleados[0].inicios", hasItem(startsWith("2026-11-23T09:00"))));

        enviar(get("/api/citas?desde=" + LUNES + "&hasta=" + LUNES), e.tokenAdmin(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void reglasDeReservaSeValidanEnLaApi() throws Exception {
        Escenario e = negocioConAgenda();
        reservar(e, LUNES + "T12:00:00", "a@test.co")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("FUERA_DE_HORARIO"));
        reservar(e, "2026-11-20T11:00:00", "a@test.co")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("ANTICIPACION_INSUFICIENTE"));
        reservar(e, LUNES + "T09:00:00", "no-es-correo")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.email").exists());

        enviar(post("/api/empleados/" + e.empleadoId() + "/dias-libres"), e.tokenAdmin(),
                Map.of("fecha", LUNES, "motivo", "Cita médica")).andExpect(status().isCreated());
        reservar(e, LUNES + "T09:00:00", "a@test.co")
                .andExpect(jsonPath("$.codigo").value("DIA_LIBRE"));
    }

    @Test
    void tresInasistenciasMarcanAlClienteYApareceEnReportes() throws Exception {
        Escenario e = negocioConAgenda();
        String[] horas = {"08:00", "09:00", "10:00"};
        long[] ids = new long[3];
        for (int i = 0; i < 3; i++) {
            String token = leer(reservar(e, LUNES + "T" + horas[i] + ":00", "falta@test.co")).get("token").asText();
            ids[i] = citas.findByToken(token).orElseThrow().getId();
        }
        enviar(patch("/api/citas/" + ids[0] + "/estado"), e.tokenAdmin(), Map.of("estado", "NO_ASISTIO"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("CITA_NO_HA_INICIADO"));

        reloj.fijar(LocalDateTime.of(2026, 11, 23, 11, 0));
        for (long id : ids) {
            enviar(patch("/api/citas/" + id + "/estado"), e.tokenAdmin(), Map.of("estado", "NO_ASISTIO"))
                    .andExpect(status().isOk());
        }

        enviar(get("/api/clientes"), e.tokenAdmin(), null)
                .andExpect(jsonPath("$[0].inasistencias").value(3))
                .andExpect(jsonPath("$[0].marcado").value(true));
        enviar(get("/api/reportes?desde=" + LUNES + "&hasta=" + LUNES), e.tokenAdmin(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCitas").value(3))
                .andExpect(jsonPath("$.inasistencias").value(3))
                .andExpect(jsonPath("$.tasaInasistencia").value(100.0))
                .andExpect(jsonPath("$.serviciosMasPedidos[0].servicio").value("Corte"))
                .andExpect(jsonPath("$.clientesMarcados", hasSize(1)));
    }

    @Test
    void recordatorioSeEnviaUnaSolaVez24HorasAntes() throws Exception {
        Escenario e = negocioConAgenda();
        String token = leer(reservar(e, LUNES + "T09:00:00", "recordar@test.co")).get("token").asText();
        Long citaId = citas.findByToken(token).orElseThrow().getId();

        reloj.fijar(LocalDateTime.of(2026, 11, 22, 8, 59));
        recordatorios.enviarPendientes();
        assertThat(citas.findById(citaId).orElseThrow().isRecordatorioEnviado()).isFalse();

        reloj.fijar(LocalDateTime.of(2026, 11, 22, 9, 0));
        recordatorios.enviarPendientes();
        recordatorios.enviarPendientes();

        assertThat(notificaciones.findByCitaIdOrderByEnviadaEn(citaId))
                .extracting(x -> x.getTipo())
                .containsExactly(TipoNotificacion.RESERVA, TipoNotificacion.RECORDATORIO);
    }

    @Test
    void permisosPorRol() throws Exception {
        Escenario e = negocioConAgenda();
        int n = SECUENCIA.get();
        String tokenEmpleado = leer(enviar(post("/api/auth/login"), null,
                Map.of("email", "ana" + n + "@test.co", "password", "Clave12345"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("EMPLEADO"))).get("token").asText();

        enviar(get("/api/servicios"), null, null).andExpect(status().isUnauthorized());
        enviar(get("/api/servicios"), tokenEmpleado, null).andExpect(status().isOk());
        enviar(post("/api/servicios"), tokenEmpleado, Map.of("nombre", "X", "duracionMinutos", 30, "precio", 1))
                .andExpect(status().isForbidden());
        enviar(get("/api/reportes?desde=" + LUNES + "&hasta=" + LUNES), tokenEmpleado, null)
                .andExpect(status().isForbidden());
        enviar(get("/api/citas?desde=" + LUNES + "&hasta=" + LUNES), tokenEmpleado, null)
                .andExpect(status().isOk());

        Escenario otro = negocioConAgenda();
        enviar(get("/api/empleados/" + otro.empleadoId() + "/horario"), e.tokenAdmin(), null)
                .andExpect(status().isNotFound());
    }

    @Test
    void documentacionOpenApiDisponible() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
}
