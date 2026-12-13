package cl.duoc.eventosgamer.api;

import static org.mockito.Mockito.mockStatic;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

@DisplayName("EventosGamerApiApplication: punto de entrada")
class EventosGamerApiApplicationTest {

    @Test
    @DisplayName("main arranca Spring Boot con la clase de la aplicación y los argumentos recibidos")
    void mainArrancaSpringBoot() {
        // Arrange
        String[] args = {"--server.port=0"};
        try (MockedStatic<SpringApplication> spring = mockStatic(SpringApplication.class)) {

            // Act
            EventosGamerApiApplication.main(args);

            // Assert
            spring.verify(() -> SpringApplication.run(EventosGamerApiApplication.class, args));
        }
    }
}
