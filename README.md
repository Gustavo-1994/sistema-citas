# Sistema de citas

Aplicación web para que negocios pequeños de servicios (barberías, consultorios, talleres) publiquen su agenda y sus clientes reserven solos desde un enlace, sin crear cuenta. Envía un recordatorio por correo un día antes para bajar las inasistencias.

## Qué hace

**Administrador**
- Registra el negocio y obtiene su página pública: `/reservar.html?negocio=mi-negocio`.
- Configura servicios (duración y precio), empleados, horarios con pausas y días libres.
- Ve la agenda por día o por semana y cambia el estado de cada cita.
- Consulta los reportes: citas por estado, tasa de inasistencia, cancelaciones tardías y servicios más pedidos.

**Empleado**
- Ve y gestiona solo su agenda.

**Cliente**
- Elige servicio, profesional y hora libre.
- Recibe un correo al reservar y otro 24 horas antes, con un enlace para confirmar, cambiar o cancelar.

## Reglas

- Un empleado no puede tener dos citas que se crucen. Una cita que termina justo cuando empieza otra sí se permite.
- La cita completa tiene que caber dentro del horario. No se puede reservar a la hora de cierre.
- Se reserva con mínimo 2 horas de anticipación (configurable).
- Cancelar es gratis hasta 4 horas antes. Después queda registrada como cancelación tardía.
- Un cliente con 3 inasistencias queda marcado, y el negocio decide si le pide confirmación.
- Al reservar se bloquea la fila del empleado, así dos personas que reservan la misma hora al tiempo no generan un cruce.

```mermaid
flowchart LR
    C[Cliente] -->|/api/public| API[Spring Boot]
    A[Admin / empleado] -->|JWT| API
    API --> DB[(MySQL)]
    API --> M[SMTP]
    T[Tarea programada] --> API
```

## Stack

Java 21, Spring Boot 3.5 (Web, JPA, Security, Validation, Mail), MySQL 8 con Flyway, JWT y Swagger. El frontend es HTML, CSS y JavaScript. Las pruebas usan JUnit 5, Mockito, MockMvc y H2.

## Cómo correrlo

```bash
cp .env.example .env
docker compose up --build
```

- App: http://localhost:8080
- Reserva de prueba: http://localhost:8080/reservar.html?negocio=barberia-demo
- Swagger: http://localhost:8080/swagger-ui.html
- Correos enviados (Mailpit): http://localhost:8025

Con `APP_DEMO=true` se crea un negocio de prueba. Usuarios: `demo@citas.co` (administrador) y `carlos@citas.co` (empleado), ambos con la contraseña `Demo12345`.

Sin Docker necesitas JDK 21, Maven y MySQL con una base `citas`:

```bash
export DB_URL="jdbc:mysql://localhost:3306/citas?serverTimezone=America/Bogota"
export DB_USER=citas DB_PASSWORD=citas
export JWT_SECRET="un-secreto-de-al-menos-32-caracteres"
mvn spring-boot:run
```

Para enviar correos reales define `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME` y `SPRING_MAIL_PASSWORD`. Si no están definidas, los correos se escriben en el log.

## Pruebas

```bash
mvn verify
```

- `ReglasAgendaTest`: valores límite de cruces, horario, anticipación y cancelación.
- `CitaServiceTest`: reservas, cancelaciones, reprogramación, inasistencias y permisos, con Mockito.
- `FlujoCitasIntegracionTest`: flujo completo con MockMvc y H2. Usa un reloj controlado para simular el paso del tiempo y probar los recordatorios y las inasistencias.

El reporte de cobertura queda en `target/site/jacoco`.

## Estructura

```
src/main/java/co/portafolio/citas/
  config/  domain/  exception/  repository/  security/  service/  web/
src/main/resources/
  db/migration/   static/
```

## Pendiente

- Lista de espera cuando se libera una hora.
- Recordatorios por WhatsApp.
- Pruebas contra MySQL real con Testcontainers.
