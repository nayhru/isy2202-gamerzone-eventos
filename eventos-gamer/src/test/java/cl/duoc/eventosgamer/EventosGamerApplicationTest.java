package cl.duoc.eventosgamer;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringApplicationRunListener;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

import cl.duoc.eventosgamer.backend.BackendClient;

@DisplayName("EventosGamerApplication: arranque de la aplicación")
class EventosGamerApplicationTest {

    // Contexto creado por main(); se guarda para cerrarlo al terminar la prueba.
    private final AtomicReference<ConfigurableApplicationContext> contexto = new AtomicReference<>();

    @AfterEach
    void cerrarContexto() {
        ConfigurableApplicationContext c = contexto.get();
        if (c != null) {
            c.close();
        }
    }

    @Test
    @DisplayName("La clase principal está anotada como aplicación Spring Boot")
    void claseAnotadaComoSpringBoot() {
        // Arrange
        Class<EventosGamerApplication> clase = EventosGamerApplication.class;

        // Act
        boolean anotada = clase.isAnnotationPresent(SpringBootApplication.class);

        // Assert
        assertThat(anotada).isTrue();
    }

    @Test
    @DisplayName("main() levanta el contexto completo con el cliente HTTPS de la API")
    void mainLevantaElContexto() {
        // Arrange
        String[] args = {
                "--server.port=0",
                "--server.ssl.enabled=false",
                "--backend.truststore=file:src/test/resources/tls/prueba-truststore.p12",
                "--backend.truststore-password=solo-para-pruebas"
        };
        SpringApplicationRunListener capturar = new SpringApplicationRunListener() {
            @Override
            public void started(ConfigurableApplicationContext context, Duration timeTaken) {
                contexto.set(context);
            }
        };

        // Act
        SpringApplication.withHook(app -> capturar, () -> EventosGamerApplication.main(args));

        // Assert
        assertThat(contexto.get()).isNotNull();
        assertThat(contexto.get().isActive()).isTrue();
        assertThat(contexto.get().getBean(BackendClient.class)).isNotNull();
    }
}
