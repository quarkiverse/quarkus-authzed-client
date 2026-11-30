package io.quarkiverse.quarkus.authzed.client.test;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.ConfigProvider;
import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.authzed.api.v1.ReadSchemaRequest;
import com.authzed.api.v1.ReadSchemaResponse;
import com.authzed.api.v1.WriteSchemaRequest;

import io.quarkiverse.authzed.client.AuthzedClient;
import io.quarkus.test.QuarkusExtensionTest;
import io.restassured.RestAssured;
import io.restassured.http.Header;
import io.restassured.response.Response;

public class DevServicesAuthzedClientTLSTest {

    @Inject
    AuthzedClient client;

    // Start unit test with your extension loaded
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = new QuarkusExtensionTest()
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class)
                    .addAsResource("application-with-tls.properties", "application.properties")
                    .addAsResource("test-schema", "test-schema"));

    @BeforeAll
    public static void setup() {
        RestAssured.useRelaxedHTTPSValidation();
    }

    @Test
    public void shouldAccessHttp() {
        Optional<String> httpUrl = ConfigProvider.getConfig().getOptionalValue("quarkus.authzed.devservices.http.url",
                String.class);
        assertTrue(httpUrl.isPresent());

        Optional<String> token = ConfigProvider.getConfig().getOptionalValue("quarkus.authzed.token", String.class);
        assertTrue(token.isPresent());

        final Response resp = RestAssured.given()
                .header(new Header("Authorization", "Bearer " + token.get()))
                .post(httpUrl.get() + "/schema/read");

        assertEquals(200, resp.statusCode());
    }

    @Test
    public void shouldAccessMetrics() {
        Optional<String> metricsUrl = ConfigProvider.getConfig().getOptionalValue("quarkus.authzed.devservices.metrics.url",
                String.class);
        assertTrue(metricsUrl.isPresent());

        final Response resp = RestAssured.given().get(metricsUrl.get() + "/metrics");
        assertEquals(200, resp.statusCode());
    }

    @Test
    public void shouldCreateSchema() {
        client.v1()
                .schemaService()
                .writeSchema(WriteSchemaRequest.newBuilder().setSchema(readSchema()).build())
                .await().atMost(Duration.ofSeconds(10));

        ReadSchemaResponse response = client.v1()
                .schemaService()
                .readSchema(ReadSchemaRequest.newBuilder().build())
                .await().atMost(Duration.ofSeconds(10));

        assertNotNull(response);
        assertNotNull(response.getSchemaText());
        assertFalse(response.getSchemaText().isEmpty());
    }

    private String readSchema() {
        try {
            return Files.readString(Path.of(DevServicesAuthzedClientTLSTest.class.getResource("/test-schema").getPath()));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
