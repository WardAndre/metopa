package metopa.identity.web;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.address=127.0.0.1"
)
class UserRegistrationIntegrationTests {

    private static final Duration REQUEST_TIMEOUT =
            Duration.ofSeconds(10);

    @LocalServerPort
    private int port;

    @Test
    void shouldRegisterUserWithMinimumLengthPassword()
            throws Exception {

        String password = "Password123!";

        assertThat(password)
                .hasSize(12);

        assertSuccessfulRegistration(password);
    }

    @Test
    void shouldRegisterUserWith128AsciiCharacters()
            throws Exception {

        String password = "a".repeat(128);

        assertThat(password)
                .hasSize(128);

        assertThat(
                password.getBytes(StandardCharsets.UTF_8)
        ).hasSize(128);

        assertSuccessfulRegistration(password);
    }

    @Test
    void shouldRegisterUserWith128MultibyteCharacters()
            throws Exception {

        String password = "é".repeat(128);

        assertThat(password)
                .hasSize(128);

        assertThat(
                password.getBytes(StandardCharsets.UTF_8)
        ).hasSize(256);

        assertSuccessfulRegistration(password);
    }

    private void assertSuccessfulRegistration(
            String password
    ) throws Exception {

        String username = createUsername();

        try (HttpClient client = createClient()) {

            CsrfToken csrfToken =
                    obtainCsrfToken(client);

            HttpResponse<String> response =
                    register(
                            client,
                            username,
                            password,
                            csrfToken
                    );

            assertThat(response.statusCode())
                    .as(
                            "Registration response body: %s",
                            response.body()
                    )
                    .isEqualTo(201);
        }
    }

    private HttpResponse<String> register(
            HttpClient client,
            String username,
            String password,
            CsrfToken csrfToken
    ) throws Exception {

        String requestBody = """
                {
                  "username": "%s",
                  "email": "%s@example.com",
                  "displayName": "Registration Test",
                  "password": "%s"
                }
                """.formatted(
                username,
                username,
                password
        );

        HttpRequest request = request("/api/users")
                .header(
                        "Content-Type",
                        MediaType.APPLICATION_JSON_VALUE
                )
                .header(
                        csrfToken.headerName(),
                        csrfToken.token()
                )
                .POST(
                        HttpRequest.BodyPublishers.ofString(
                                requestBody,
                                StandardCharsets.UTF_8
                        )
                )
                .build();

        return send(client, request);
    }

    private CsrfToken obtainCsrfToken(
            HttpClient client
    ) throws Exception {

        HttpRequest request =
                request("/api/auth/csrf")
                        .GET()
                        .build();

        HttpResponse<String> response =
                send(client, request);

        assertThat(response.statusCode())
                .isEqualTo(200);

        String headerName =
                JsonPath.read(
                        response.body(),
                        "$.headerName"
                );

        String token =
                JsonPath.read(
                        response.body(),
                        "$.token"
                );

        assertThat(headerName)
                .isNotBlank();

        assertThat(token)
                .isNotBlank();

        return new CsrfToken(
                headerName,
                token
        );
    }

    private HttpClient createClient() {
        return HttpClient.newBuilder()
                .cookieHandler(
                        new CookieManager(
                                null,
                                CookiePolicy.ACCEPT_ALL
                        )
                )
                .connectTimeout(REQUEST_TIMEOUT)
                .followRedirects(
                        HttpClient.Redirect.NEVER
                )
                .build();
    }

    private HttpRequest.Builder request(
            String path
    ) {
        return HttpRequest.newBuilder()
                .uri(
                        URI.create(
                                "http://127.0.0.1:"
                                        + port
                                        + path
                        )
                )
                .timeout(REQUEST_TIMEOUT)
                .header(
                        "Accept",
                        "application/json, application/problem+json"
                );
    }

    private HttpResponse<String> send(
            HttpClient client,
            HttpRequest request
    ) throws Exception {

        return client.send(
                request,
                HttpResponse.BodyHandlers.ofString(
                        StandardCharsets.UTF_8
                )
        );
    }

    private String createUsername() {
        return "reg" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12);
    }

    private record CsrfToken(
            String headerName,
            String token
    ) {
    }
}