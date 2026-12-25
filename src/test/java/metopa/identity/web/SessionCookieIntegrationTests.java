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
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.address=127.0.0.1"
)
class SessionCookieIntegrationTests {

    private static final String PASSWORD =
            "StrongPassword123!";

    private static final String SESSION_COOKIE_NAME =
            "JSESSIONID";

    private static final Duration REQUEST_TIMEOUT =
            Duration.ofSeconds(10);

    @LocalServerPort
    private int port;

    @Autowired
    private IdentityService identityService;

    @Test
    void shouldIssueSessionCookieWithHttpOnlyAndSameSiteLax()
            throws Exception {

        try (HttpClient client = createClient()) {

            HttpResponse<String> response = get(
                    client,
                    "/api/auth/csrf"
            );

            assertThat(response.statusCode())
                    .isEqualTo(200);

            String sessionCookie =
                    extractSessionCookie(response);

            assertThat(extractSessionId(sessionCookie))
                    .isNotBlank();

            assertSessionCookiePolicy(sessionCookie);
        }
    }

    @Test
    void shouldPreserveSessionCookiePolicyAfterLoginRotation()
            throws Exception {

        String username = createUser();

        try (HttpClient client = createClient()) {

            HttpResponse<String> csrfResponse = get(
                    client,
                    "/api/auth/csrf"
            );

            assertThat(csrfResponse.statusCode())
                    .isEqualTo(200);

            String anonymousCookie =
                    extractSessionCookie(csrfResponse);

            String anonymousSessionId =
                    extractSessionId(anonymousCookie);

            CsrfToken csrfToken =
                    extractCsrfToken(csrfResponse);

            HttpResponse<String> loginResponse = login(
                    client,
                    username,
                    PASSWORD,
                    csrfToken
            );

            assertThat(loginResponse.statusCode())
                    .isEqualTo(200);

            String authenticatedCookie =
                    extractSessionCookie(loginResponse);

            String authenticatedSessionId =
                    extractSessionId(authenticatedCookie);

            assertThat(authenticatedSessionId)
                    .isNotBlank()
                    .isNotEqualTo(anonymousSessionId);

            assertAuthenticated(client, username);

            assertSessionCannotAuthenticate(
                    anonymousSessionId
            );

            assertSessionCookiePolicy(
                    authenticatedCookie
            );
        }
    }

    private String createUser() {

        String username = "cookie" +
                UUID.randomUUID()
                        .toString()
                        .substring(0, 8);

        identityService.createUser(
                new CreateUserCommand(
                        username,
                        username + "@example.com",
                        "Session Cookie Test User",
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

    private CsrfToken extractCsrfToken(
            HttpResponse<String> response
    ) {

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

    private String extractSessionCookie(
            HttpResponse<String> response
    ) {

        List<String> sessionCookies =
                response.headers()
                        .allValues("Set-Cookie")
                        .stream()
                        .filter(cookie ->
                                cookie.startsWith(
                                        SESSION_COOKIE_NAME + "="
                                )
                        )
                        .toList();

        assertThat(sessionCookies)
                .as("JSESSIONID Set-Cookie headers")
                .hasSize(1);

        return sessionCookies.getFirst();
    }

    private String extractSessionId(String cookie) {

        String cookiePair = cookie.split(";", 2)[0];

        String sessionId = cookiePair.substring(
                SESSION_COOKIE_NAME.length() + 1
        );

        assertThat(sessionId)
                .isNotBlank();

        return sessionId;
    }

    private void assertSessionCookiePolicy(
            String cookie
    ) {

        List<String> attributes =
                Arrays.stream(cookie.split(";"))
                        .skip(1)
                        .map(String::strip)
                        .map(attribute ->
                                attribute.toLowerCase(Locale.ROOT)
                        )
                        .toList();

        assertThat(attributes)
                .as("Session cookie security attributes")
                .contains("httponly");

        assertThat(attributes)
                .as("Explicit SameSite=Lax policy")
                .contains("samesite=lax");
    }

    private HttpResponse<String> login(
            HttpClient client,
            String username,
            String password,
            CsrfToken csrfToken
    ) throws Exception {

        String form = "username=" + encode(username)
                + "&password=" + encode(password);

        HttpRequest request = request("/api/auth/login")
                .header(
                        "Content-Type",
                        MediaType.APPLICATION_FORM_URLENCODED_VALUE
                )
                .header(
                        csrfToken.headerName(),
                        csrfToken.token()
                )
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();

        return send(client, request);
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

    private void assertSessionCannotAuthenticate(
            String sessionId
    ) throws Exception {

        try (HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build()) {

            HttpRequest request = request("/api/auth/me")
                    .header(
                            "Cookie",
                            SESSION_COOKIE_NAME + "=" + sessionId
                    )
                    .GET()
                    .build();

            HttpResponse<String> response = send(
                    client,
                    request
            );

            assertThat(response.statusCode())
                    .isEqualTo(401);

            assertThat(
                    JsonPath.<String>read(
                            response.body(),
                            "$.title"
                    )
            ).isEqualTo("Authentication required");
        }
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