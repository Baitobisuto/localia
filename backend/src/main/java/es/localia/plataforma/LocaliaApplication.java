package es.localia.plataforma;

import es.localia.plataforma.config.AltaAdministradorRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class LocaliaApplication {
    // Arranca la API y aplica las migraciones; con --crear-administrador o --restablecer-contrasena ejecuta el CLI sin servidor web y termina.
    public static void main(String[] args) {
        SpringApplication aplicacion = new SpringApplication(LocaliaApplication.class);
        if (AltaAdministradorRunner.esModoCli(args)) {
            aplicacion.setWebApplicationType(WebApplicationType.NONE);
            ConfigurableApplicationContext contexto = aplicacion.run(args);
            System.exit(SpringApplication.exit(contexto));
        }
        aplicacion.run(args);
    }
}
