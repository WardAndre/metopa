package metopa.identity.web;

import com.jayway.jsonpath.JsonPath;
import metopa.identity.CreateUserCommand;
import metopa.identity.IdentityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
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
class SecurityErrorResponseIntegrationTests {

    private static final String PASSWORD = "StrongPassword123!";

    private static final Duration REQUEST_TIMEOUT =
            Duration.ofSeconds(10);

    @LocalServerPort
    private int port;

    @Autowired
    private IdentityService identityService;

    @Test
    void shouldRejectLoginWithoutCsrfWithForbiddenStatus()
            throws Exception {

        String username = createUser();

        try (HttpClient client = createClient()) {

            HttpResponse<String> response = login(
                    client,
                    username,
                    PASSWORD,
                    null
            );

            assertForbidden(response);
            assertUnauthenticated(client);
        }
    }

    @Test
    void shouldRejectLoginWithInvalidCsrf()
            throws Exception {

        String username = createUser();

        try (HttpClient client = createClient()) {

            CsrfToken validToken = obtainCsrfToken(client);

            CsrfToken invalidToken = new CsrfToken(
                    validToken.headerName(),
                    "invalid-csrf-token"
            );

            HttpResponse<String> response = login(
                    client,
                    username,
                    PASSWORD,
                    invalidToken
            );

            assertForbidden(response);
            assertUnauthenticated(client);
        }
    }

    @Test
    void shouldRejectInvalidCredentialsWithValidCsrf()
            throws Exception {

        String username = createUser();

        try (HttpClient client = createClient()) {

            CsrfToken csrfToken = obtainCsrfToken(client);

            HttpResponse<String> response = login(
                    client,
                    username,
                    "wrong-password",
                    csrfToken
            );

            assertProblem(
                    response,
                    401,
                    "Authentication failed",
                    "Invalid username or password."
            );

            assertUnauthenticated(client);
        }
    }

    @Test
    void shouldAuthenticateWithValidCredentialsAndCsrf()
            throws Exception {

        String username = createUser();

        try (HttpClient client = createClient()) {

            CsrfToken csrfToken = obtainCsrfToken(client);

            HttpResponse<String> response = login(
                    client,
                    username,
                    PASSWORD,
                    csrfToken
            );

            assertThat(response.statusCode())
                    .isEqualTo(200);

            assertAuthenticated(client, username);
        }
    }

    @Test
    void shouldRejectLogoutWithoutCsrfAndPreserveAuthentication()
            throws Exception {

        String username = createUser();

        try (HttpClient client = createClient()) {

            CsrfToken csrfToken = obtainCsrfToken(client);

            HttpResponse<String> loginResponse = login(
                    client,
                    username,
                    PASSWORD,
                    csrfToken
            );

            assertThat(loginResponse.statusCode())
                    .isEqualTo(200);

            assertAuthenticated(client, username);

            HttpRequest logoutRequest = request("/api/auth/logout")
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> logoutResponse = send(
                    client,
                    logoutRequest
            );

            assertForbidden(logoutResponse);
            assertAuthenticated(client, username);
        }
    }

    @Test
    void shouldLogoutWithValidCsrfAndInvalidateAuthentication()
            throws Exception {

        String username = createUser();

        try (HttpClient client = createClient()) {

            CsrfToken loginCsrfToken = obtainCsrfToken(client);

            HttpResponse<String> loginResponse = login(
                    client,
                    username,
                    PASSWORD,
                    loginCsrfToken
            );

            assertThat(loginResponse.statusCode())
                    .isEqualTo(200);

            assertAuthenticated(client, username);

            CsrfToken logoutCsrfToken = obtainCsrfToken(client);

            HttpRequest logoutRequest = request("/api/auth/logout")
                    .header(
                            logoutCsrfToken.headerName(),
                            logoutCsrfToken.token()
                    )
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> logoutResponse = send(
                    client,
                    logoutRequest
            );

            assertThat(logoutResponse.statusCode())
                    .isEqualTo(200);

            assertUnauthenticated(client);
        }
    }

    @Test
    void shouldRejectUnauthenticatedAccessWithUnauthorizedStatus()
            throws Exception {

        try (HttpClient client = createClient()) {

            assertUnauthenticated(client);
        }
    }

    @Test
    void shouldRejectDirectUnauthenticatedAccessToErrorEndpoint()
            throws Exception {

        try (HttpClient client = createClient()) {

            HttpResponse<String> response = get(
                    client,
                    "/error"
            );

            assertAuthenticationRequired(response);
        }
    }

    @Test
    void shouldAllowUnauthenticatedAccessToPublicWorkDiscovery()
            throws Exception {

        try (HttpClient client = createClient()) {

            HttpResponse<String> response = get(
                    client,
                    "/api/works"
            );

            assertThat(response.statusCode())
                    .isEqualTo(200);
        }
    }

    private String createUser() {

        String username = "security" +
                UUID.randomUUID()
                        .toString()
                        .substring(0, 8);

        identityService.createUser(
                new CreateUserCommand(
                        username,
                        username + "@example.com",
                        "Security Test User",
                        PASSWORD
                )
        );

        return username;
    }

    private HttpClient createClient() {

        CookieManager cookieManager = new CookieManager(
                null,
                CookiePolicy.ACCEPT_ORIGINAL_SERVER
        );

        return HttpClient.newBuilder()
                .cookieHandler(cookieManager)
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    private CsrfToken obtainCsrfToken(HttpClient client)
            throws Exception {

        HttpResponse<String> response = get(
                client,
                "/api/auth/csrf"
        );

        assertThat(response.statusCode())
                .isEqualTo(200);

        String headerName = JsonPath.read(
                response.body(),
                "$.headerName"
        );

        String token = JsonPath.read(
                response.body(),
                "$.token"
        );

        assertThat(headerName).isNotBlank();
        assertThat(token).isNotBlank();

        return new CsrfToken(headerName, token);
    }

    private HttpResponse<String> login(
            HttpClient client,
            String username,
            String password,
            CsrfToken csrfToken
    ) throws Exception {

        String form = "username=" + encode(username)
                + "&password=" + encode(password);

        HttpRequest.Builder builder = request("/api/auth/login")
                .header(
                        "Content-Type",
                        MediaType.APPLICATION_FORM_URLENCODED_VALUE
                );

        if (csrfToken != null) {
            builder.header(
                    csrfToken.headerName(),
                    csrfToken.token()
            );
        }

        HttpRequest request = builder
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();

        return send(client, request);
    }

    private HttpResponse<String> get(
            HttpClient client,
            String path
    ) throws Exception {

        return send(
                client,
                request(path)
                        .GET()
                        .build()
        );
    }

    private HttpRequest.Builder request(String path) {

        return HttpRequest.newBuilder()
                .uri(URI.create(
                        "http://127.0.0.1:" + port + path
                ))
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", MediaType.APPLICATION_JSON_VALUE);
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

    private void assertUnauthenticated(HttpClient client)
            throws Exception {

        assertAuthenticationRequired(
                get(client, "/api/auth/me")
        );
    }

    private void assertAuthenticated(
            HttpClient client,
            String username
    ) throws Exception {

        HttpResponse<String> response = get(
                client,
                "/api/auth/me"
        );

        assertThat(response.statusCode())
                .isEqualTo(200);

        assertThat(
                JsonPath.<String>read(
                        response.body(),
                        "$.username"
                )
        ).isEqualTo(username);
    }

    private void assertForbidden(HttpResponse<String> response) {

        assertProblem(
                response,
                403,
                "Access denied",
                "Access to this resource is denied."
        );
    }

    private void assertAuthenticationRequired(
            HttpResponse<String> response
    ) {

        assertProblem(
                response,
                401,
                "Authentication required",
                "Authentication is required to access this resource."
        );
    }

    private void assertProblem(
            HttpResponse<String> response,
            int expectedStatus,
            String expectedTitle,
            String expectedDetail
    ) {

        assertThat(response.statusCode())
                .isEqualTo(expectedStatus);

        String contentType = response.headers()
                .firstValue("Content-Type")
                .orElseThrow();

        assertThat(
                MediaType.parseMediaType(contentType)
                        .isCompatibleWith(
                                MediaType.APPLICATION_PROBLEM_JSON
                        )
        ).isTrue();

        assertThat(
                JsonPath.<Integer>read(
                        response.body(),
                        "$.status"
                )
        ).isEqualTo(expectedStatus);

        assertThat(
                JsonPath.<String>read(
                        response.body(),
                        "$.title"
                )
        ).isEqualTo(expectedTitle);

        assertThat(
                JsonPath.<String>read(
                        response.body(),
                        "$.detail"
                )
        ).isEqualTo(expectedDetail);
    }

    private String encode(String value) {

        return URLEncoder.encode(
                value,
                StandardCharsets.UTF_8
        );
    }

    private record CsrfToken(
            String headerName,
            String token
    ) {
    }
}
