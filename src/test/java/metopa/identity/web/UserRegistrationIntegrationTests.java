package metopa.identity.web;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URLEncoder;
import java.text.Normalizer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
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

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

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

    @Test
    void shouldRejectPasswordBelowMinimumLength()
            throws Exception {

        String password = "a".repeat(11);

        assertThat(password)
                .hasSize(11);

        assertRejectedRegistration(password);
    }

    @Test
    void shouldRejectPasswordAboveMaximumLength()
            throws Exception {

        String password = "a".repeat(129);

        assertThat(password)
                .hasSize(129);

        assertRejectedRegistration(password);
    }

    @Test
    void shouldRejectPasswordThatDiffersAfter72Bytes()
            throws Exception {

        String password = "a".repeat(128);

        String incorrectPassword =
                password.substring(0, 127) + "b";

        String username = registerUser(password);

        assertRejectedLogin(
                username,
                incorrectPassword
        );

        assertSuccessfulLogin(
                username,
                password
        );
    }

    @Test
    void shouldPreserveWhitespaceAndUnicodeDuringRegistrationAndLogin()
            throws Exception {

        String password = "  SenhaSegura-é-2026!  ";

        String trimmedPassword =
                password.strip();

        String normalizedPassword =
                Normalizer.normalize(
                        password,
                        Normalizer.Form.NFD
                );

        assertThat(trimmedPassword)
                .isNotEqualTo(password);

        assertThat(normalizedPassword)
                .isNotEqualTo(password);

        String username = registerUser(password);

        assertRejectedLogin(
                username,
                trimmedPassword
        );

        assertRejectedLogin(
                username,
                normalizedPassword
        );

        assertSuccessfulLogin(
                username,
                password
        );
    }

    @Test
    void shouldAuthenticateLegacyBcryptAccountWithoutChangingStoredHash()
            throws Exception {

        UUID userId = UUID.randomUUID();

        String username = createUsername();

        String password = "LegacyPassword2026!";

        BCryptPasswordEncoder bcryptPasswordEncoder =
                new BCryptPasswordEncoder();

        String legacyHash =
                "{bcrypt}"
                        + bcryptPasswordEncoder.encode(password);

        int insertedRows =
                jdbcTemplate.update(
                        """
                        INSERT INTO user_account (
                            id,
                            username,
                            email,
                            display_name,
                            created_at,
                            password_hash,
                            role
                        )
                        VALUES (
                            ?, ?, ?, ?,
                            CURRENT_TIMESTAMP,
                            ?, 'USER'
                        )
                        """,
                        userId,
                        username,
                        username + "@example.com",
                        "Legacy Account Test",
                        legacyHash
                );

        assertThat(insertedRows)
                .isEqualTo(1);

        assertRejectedLogin(
                username,
                "IncorrectPassword2026!"
        );

        assertSuccessfulLogin(
                username,
                password
        );

        String persistedHash =
                jdbcTemplate.queryForObject(
                        """
                        SELECT password_hash
                        FROM user_account
                        WHERE id = ?
                        """,
                        String.class,
                        userId
                );

        assertThat(persistedHash)
                .startsWith("{bcrypt}")
                .isEqualTo(legacyHash);
    }

    private HttpResponse<String> login(
            HttpClient client,
            String username,
            String password
    ) throws Exception {

        CsrfToken csrfToken =
                obtainCsrfToken(client);

        String requestBody =
                "username="
                        + URLEncoder.encode(
                        username,
                        StandardCharsets.UTF_8
                )
                        + "&password="
                        + URLEncoder.encode(
                        password,
                        StandardCharsets.UTF_8
                );

        HttpRequest request =
                request("/api/auth/login")
                        .header(
                                "Content-Type",
                                MediaType.APPLICATION_FORM_URLENCODED_VALUE
                                        + ";charset=UTF-8"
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

    private void assertSuccessfulLogin(
            String username,
            String password
    ) throws Exception {

        try (HttpClient client = createClient()) {

            HttpResponse<String> response =
                    login(
                            client,
                            username,
                            password
                    );

            assertThat(response.statusCode())
                    .as(
                            "Login response body: %s",
                            response.body()
                    )
                    .isEqualTo(200);

            HttpResponse<String> currentUserResponse =
                    send(
                            client,
                            request("/api/auth/me")
                                    .GET()
                                    .build()
                    );

            assertThat(currentUserResponse.statusCode())
                    .isEqualTo(200);

            assertContentType(
                    currentUserResponse,
                    MediaType.APPLICATION_JSON
            );

            String authenticatedUsername =
                    JsonPath.read(
                            currentUserResponse.body(),
                            "$.username"
                    );

            assertThat(authenticatedUsername)
                    .isEqualTo(username);
        }
    }

    private void assertRejectedLogin(
            String username,
            String password
    ) throws Exception {

        try (HttpClient client = createClient()) {

            HttpResponse<String> response =
                    login(
                            client,
                            username,
                            password
                    );

            assertThat(response.statusCode())
                    .as(
                            "Rejected login response body: %s",
                            response.body()
                    )
                    .isEqualTo(401);

            assertContentType(
                    response,
                    MediaType.APPLICATION_PROBLEM_JSON
            );

            String title =
                    JsonPath.read(
                            response.body(),
                            "$.title"
                    );

            Integer status =
                    JsonPath.read(
                            response.body(),
                            "$.status"
                    );

            String detail =
                    JsonPath.read(
                            response.body(),
                            "$.detail"
                    );

            assertThat(title)
                    .isEqualTo("Authentication failed");

            assertThat(status)
                    .isEqualTo(401);

            assertThat(detail)
                    .isEqualTo("Invalid username or password.");

            HttpResponse<String> currentUserResponse =
                    send(
                            client,
                            request("/api/auth/me")
                                    .GET()
                                    .build()
                    );

            assertThat(currentUserResponse.statusCode())
                    .isEqualTo(401);
        }
    }

    private void assertSuccessfulRegistration(
            String password
    ) throws Exception {

        String username = registerUser(password);

        assertSuccessfulLogin(
                username,
                password
        );
    }

    private String registerUser(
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

            assertContentType(
                    response,
                    MediaType.APPLICATION_JSON
            );

            UUID userId =
                    extractRegisteredUserId(response);

            assertPersistedPasswordHash(
                    userId,
                    username,
                    password
            );
        }

        return username;
    }

    private void assertRejectedRegistration(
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
                    .isEqualTo(400);

            assertContentType(
                    response,
                    MediaType.APPLICATION_PROBLEM_JSON
            );

            String title =
                    JsonPath.read(
                            response.body(),
                            "$.title"
                    );

            Integer status =
                    JsonPath.read(
                            response.body(),
                            "$.status"
                    );

            String detail =
                    JsonPath.read(
                            response.body(),
                            "$.detail"
                    );

            assertThat(title)
                    .isEqualTo("Invalid account data");

            assertThat(status)
                    .isEqualTo(400);

            assertThat(detail)
                    .isEqualTo(
                            "One or more account fields are invalid."
                    );

            assertUserWasNotPersisted(username);
        }
    }

    private UUID extractRegisteredUserId(
            HttpResponse<String> response
    ) {

        Map<String, Object> responseBody =
                JsonPath.read(
                        response.body(),
                        "$"
                );

        assertThat(responseBody)
                .containsOnlyKeys("id");

        Object id = responseBody.get("id");

        assertThat(id)
                .isInstanceOf(String.class);

        return UUID.fromString((String) id);
    }

    private void assertPersistedPasswordHash(
            UUID userId,
            String username,
            String password
    ) {

        String passwordHash =
                jdbcTemplate.queryForObject(
                        """
                        SELECT password_hash
                        FROM user_account
                        WHERE id = ?
                          AND username = ?
                          AND email = ?
                        """,
                        String.class,
                        userId,
                        username,
                        username + "@example.com"
                );

        assertThat(passwordHash)
                .isNotBlank()
                .startsWith("{argon2}$argon2id$")
                .isNotEqualTo(password);

        assertThat(passwordHash.length())
                .isLessThanOrEqualTo(255);

        assertThat(
                passwordEncoder.matches(
                        password,
                        passwordHash
                )
        ).isTrue();
    }

    private void assertUserWasNotPersisted(
            String username
    ) {

        Long count =
                jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM user_account
                        WHERE username = ?
                           OR email = ?
                        """,
                        Long.class,
                        username,
                        username + "@example.com"
                );

        assertThat(count)
                .isZero();
    }

    private void assertContentType(
            HttpResponse<String> response,
            MediaType expectedContentType
    ) {

        String contentType =
                response.headers()
                        .firstValue("Content-Type")
                        .orElseThrow();

        MediaType actualContentType =
                MediaType.parseMediaType(contentType);

        assertThat(
                actualContentType.isCompatibleWith(
                        expectedContentType
                )
        ).isTrue();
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