package co.portafolio.citas.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String zonaHoraria,
        String urlPublica,
        String correoRemitente,
        Jwt jwt,
        Recordatorio recordatorio) {

    public record Jwt(String secreto, long expiracionMinutos) {
    }

    public record Recordatorio(int horasAntes) {
    }
}
