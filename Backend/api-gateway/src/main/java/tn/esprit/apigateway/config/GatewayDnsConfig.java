package tn.esprit.apigateway.config;

import java.time.Duration;

import org.springframework.cloud.gateway.config.HttpClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class GatewayDnsConfig {

    @Bean
    HttpClientCustomizer serviceDnsCache() {
        // Docker peut réattribuer une adresse IP dès le redémarrage d'un service.
        return client -> client.resolver(dns -> dns.cacheMaxTimeToLive(Duration.ofSeconds(5)));
    }
}
