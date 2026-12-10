package es.localia.plataforma.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import java.time.Clock;

@Configuration
@EnableScheduling
public class RelojConfig {
    // Reloj único e inyectable para que caducidades, agenda y ranking sean deterministas en tests.
    @Bean
    public Clock reloj() { return Clock.systemUTC(); }
}
