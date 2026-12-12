package co.portafolio.ciudadana;

import co.portafolio.ciudadana.config.AppProperties;
import co.portafolio.ciudadana.service.UsuarioService;
import java.util.TimeZone;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableConfigurationProperties(AppProperties.class)
public class CiudadanaApplication {

    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Bogota"));
        SpringApplication.run(CiudadanaApplication.class, args);
    }

    @Bean
    ApplicationRunner moderadorInicial(AppProperties props, UsuarioService usuarios) {
        return args -> {
            AppProperties.Moderador m = props.moderador();
            if (m != null) {
                usuarios.asegurarModerador(m.nombre(), m.email(), m.password());
            }
        };
    }
}
