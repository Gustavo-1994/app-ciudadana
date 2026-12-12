package co.portafolio.ciudadana.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(String zonaHoraria, Jwt jwt, Fotos fotos, Moderador moderador) {

    public record Jwt(String secreto, long expiracionMinutos) {
    }

    public record Fotos(String directorio, String urlBase) {
    }

    public record Moderador(String nombre, String email, String password) {
    }
}
