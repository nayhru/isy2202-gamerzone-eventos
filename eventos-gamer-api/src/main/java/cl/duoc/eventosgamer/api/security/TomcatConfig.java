package cl.duoc.eventosgamer.api.security;

import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TomcatConfig {

    // Corrección ZAP (Proxy Disclosure): Tomcat respondía TRACE por su cuenta con la cabecera Allow,
    // revelando los métodos aceptados. Se deja pasar TRACE para que lo rechace el firewall de Spring
    // Security (405 sin Allow), igual que OPTIONS y TRACK; la aplicación nunca lo procesa.
    @Bean
    public WebServerFactoryCustomizer<TomcatServletWebServerFactory> traceAlFirewall() {
        return factory -> factory.addConnectorCustomizers(connector -> connector.setAllowTrace(true));
    }
}
