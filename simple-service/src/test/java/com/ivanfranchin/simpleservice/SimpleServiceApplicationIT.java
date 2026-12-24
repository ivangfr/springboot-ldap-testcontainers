package com.ivanfranchin.simpleservice;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.containers.BindMode;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.IOException;
import java.util.stream.Stream;

@Testcontainers
@AutoConfigureRestTestClient
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class SimpleServiceApplicationIT {

    private static final String API_PUBLIC = "/api/public";
    private static final String API_PRIVATE = "/api/private";

    private static final String BGATES_VALID_USERNAME = "bgates";
    private static final String BGATES_VALID_PASSWORD = "123";

    private static final int OPENLDAP_EXPOSED_PORT = 389;

    @Autowired
    private RestTestClient restTestClient;

    @Container
    private static final GenericContainer<?> openldapContainer = new GenericContainer<>("osixia/openldap:1.5.0")
            .withNetworkAliases("openldap")
            .withEnv("LDAP_ORGANISATION", "MyCompany Inc.")
            .withEnv("LDAP_DOMAIN", "mycompany.com")
            .withExposedPorts(OPENLDAP_EXPOSED_PORT)
            .withFileSystemBind(
                    System.getProperty("user.dir") + "/src/main/resources/ldap-mycompany-com.ldif",
                    "/ldap/ldap-mycompany-com.ldif",
                    BindMode.READ_ONLY)
            .waitingFor(Wait.forLogMessage(".*slapd starting.*\\n", 1));

    @DynamicPropertySource
    static void dynamicProperties(DynamicPropertyRegistry registry) {
        String openldapUrl = String.format("ldap://localhost:%s", openldapContainer.getMappedPort(OPENLDAP_EXPOSED_PORT));
        registry.add("spring.ldap.urls", () -> openldapUrl);
    }

    @BeforeAll
    static void beforeAll() throws IOException, InterruptedException {
        openldapContainer.execInContainer("ldapadd", "-x", "-D", "cn=admin,dc=mycompany,dc=com", "-w", "admin", "-H", "ldap://", "-f", "ldap/ldap-mycompany-com.ldif");
    }

    @Test
    void testGetPublicString() {
        restTestClient.get().uri(API_PUBLIC)
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("It is public.");
    }

    @Test
    void testGetPrivateStringWithoutAuthentication() {
        restTestClient.get().uri(API_PRIVATE)
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void testGetPrivateStringWithValidCredentials() {
        restTestClient.get().uri(API_PRIVATE)
                .headers(headers -> headers.setBasicAuth(BGATES_VALID_USERNAME, BGATES_VALID_PASSWORD))
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("bgates, it is private.");
    }

    @ParameterizedTest
    @MethodSource("provideInvalidCredentials")
    void testGetPrivateStringWithInvalidCredentials(String username, String password) {
        restTestClient.get().uri(API_PRIVATE)
                .headers(headers -> headers.setBasicAuth(username, password))
                .exchange()
                .expectStatus().isUnauthorized();
    }

    private static Stream<Arguments> provideInvalidCredentials() {
        return Stream.of(
                Arguments.of("", ""),
                Arguments.of(" ", " "),
                Arguments.of(BGATES_VALID_USERNAME, "invalid_password"),
                Arguments.of("invalid_username", BGATES_VALID_PASSWORD)
        );
    }
}
