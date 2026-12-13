package cl.duoc.eventosgamer.api.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.apache.catalina.connector.Connector;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.tomcat.TomcatConnectorCustomizer;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;

@DisplayName("TomcatConfig: TRACE se deriva al firewall de Spring Security")
class TomcatConfigTest {

    @Test
    @DisplayName("El personalizador habilita TRACE en el conector para que lo rechace el firewall con 405")
    void habilitaTraceEnElConector() {
        // Arrange
        WebServerFactoryCustomizer<TomcatServletWebServerFactory> personalizador = new TomcatConfig().traceAlFirewall();
        TomcatServletWebServerFactory fabrica = mock(TomcatServletWebServerFactory.class);
        Connector conector = mock(Connector.class);
        ArgumentCaptor<TomcatConnectorCustomizer> captor = ArgumentCaptor.forClass(TomcatConnectorCustomizer.class);

        // Act
        personalizador.customize(fabrica);
        verify(fabrica).addConnectorCustomizers(captor.capture());
        captor.getValue().customize(conector);

        // Assert
        verify(conector).setAllowTrace(true);
        verify(fabrica).addConnectorCustomizers(any(TomcatConnectorCustomizer.class));
    }
}
