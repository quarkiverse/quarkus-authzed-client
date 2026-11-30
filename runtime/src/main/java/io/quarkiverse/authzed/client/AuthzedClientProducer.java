package io.quarkiverse.authzed.client;

import jakarta.annotation.PreDestroy;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.enterprise.inject.Reserve;
import jakarta.inject.Singleton;

import io.quarkiverse.authzed.runtime.config.AuthzedConfig;
import io.quarkus.tls.TlsConfigurationRegistry;

@ApplicationScoped
public class AuthzedClientProducer {

    private AuthzedClient client;

    @Reserve
    @Priority(0)
    @Singleton
    @Produces
    public AuthzedClient create(AuthzedConfig config, TlsConfigurationRegistry tlsRegistry) {
        client = new AuthzedClient(config, tlsRegistry);
        return client;
    }

    @PreDestroy
    public void destroy() {
        if (client != null) {
            try {
                client.close();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }
}
