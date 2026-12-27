package metopa.identity.web;

import metopa.identity.CreateUserCommand;
import metopa.identity.IdentityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Arrays;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CurrentUserRolesIntegrationTests {

    private static final String CURRENT_USER_PATH =
            "/api/auth/me";

    private static final String LOGIN_PATH =
            "/api/auth/login";

    private static final String PASSWORD =
            "CurrentUserRolesPassword123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IdentityService identityService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldRejectUnauthenticatedCurrentUserRequest()
            throws Exception {

        mockMvc.perform(get(CURRENT_USER_PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(content()
                        .contentTypeCompatibleWith(
                                MediaType.APPLICATION_PROBLEM_JSON
                        ))
                .andExpect(jsonPath("$.title")
                        .value("Authentication required"))
                .andExpect(jsonPath("$.status")
                        .value(401))
                .andExpect(jsonPath("$.detail")
                        .value(
                                "Authentication is required to access this resource."
                        ))
                .andExpect(jsonPath("$.username")
                        .doesNotExist())
                .andExpect(jsonPath("$.roles")
                        .doesNotExist());
    }

    @Test
    void shouldReturnUserRoleForRegularAccount()
            throws Exception {

        String username = createAccount();

        MockHttpSession session = login(username);

        mockMvc.perform(
                        get(CURRENT_USER_PATH)
                                .session(session)
                )
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        ))
                .andExpect(jsonPath("$.username")
                        .value(username))
                .andExpect(jsonPath("$.roles")
                        .isArray())
                .andExpect(jsonPath("$.roles.length()")
                        .value(1))
                .andExpect(jsonPath("$.roles[0]")
                        .value("USER"));
    }

    @Test
    void shouldReturnUserAndAdminRolesForAdminAccount()
            throws Exception {

        String username = createAccount();

        promoteTestAccountToAdmin(username);

        MockHttpSession session = login(username);

        mockMvc.perform(
                        get(CURRENT_USER_PATH)
                                .session(session)
                )
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        ))
                .andExpect(jsonPath("$.username")
                        .value(username))
                .andExpect(jsonPath("$.roles")
                        .isArray())
                .andExpect(jsonPath("$.roles.length()")
                        .value(2))
                .andExpect(jsonPath("$.roles[0]")
                        .value("USER"))
                .andExpect(jsonPath("$.roles[1]")
                        .value("ADMIN"));
    }

    @Test
    void shouldReturnRecognizedRolesInDeterministicOrderWithoutDuplicates()
            throws Exception {

        var currentAuthentication = createAuthentication(
                "role-mapping-probe",
                "ROLE_ADMIN",
                "ROLE_UNKNOWN",
                "ROLE_USER",
                "ROLE_ADMIN",
                "ROLE_USER",
                "custom:permission"
        );

        mockMvc.perform(
                        get(CURRENT_USER_PATH)
                                .with(authentication(
                                        currentAuthentication
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username")
                        .value("role-mapping-probe"))
                .andExpect(jsonPath("$.roles")
                        .isArray())
                .andExpect(jsonPath("$.roles.length()")
                        .value(2))
                .andExpect(jsonPath("$.roles[0]")
                        .value("USER"))
                .andExpect(jsonPath("$.roles[1]")
                        .value("ADMIN"));
    }

    @Test
    void shouldNotInferUserRoleFromAdminAuthority()
            throws Exception {

        var currentAuthentication = createAuthentication(
                "admin-authority-probe",
                "ROLE_ADMIN"
        );

        mockMvc.perform(
                        get(CURRENT_USER_PATH)
                                .with(authentication(
                                        currentAuthentication
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username")
                        .value("admin-authority-probe"))
                .andExpect(jsonPath("$.roles")
                        .isArray())
                .andExpect(jsonPath("$.roles.length()")
                        .value(1))
                .andExpect(jsonPath("$.roles[0]")
                        .value("ADMIN"));
    }

    @Test
    void shouldReturnEmptyRolesForUnrecognizedAuthorities()
            throws Exception {

        var currentAuthentication = createAuthentication(
                "unknown-authority-probe",
                "ROLE_UNKNOWN",
                "custom:permission"
        );

        mockMvc.perform(
                        get(CURRENT_USER_PATH)
                                .with(authentication(
                                        currentAuthentication
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username")
                        .value("unknown-authority-probe"))
                .andExpect(jsonPath("$.roles")
                        .isArray())
                .andExpect(jsonPath("$.roles")
                        .isEmpty());
    }

    private String createAccount() {

        String username =
                "roles-" + UUID.randomUUID();

        identityService.createUser(
                new CreateUserCommand(
                        username,
                        username + "@example.com",
                        "Current User Roles Test",
                        PASSWORD
                )
        );

        return username;
    }

    private void promoteTestAccountToAdmin(
            String username
    ) {
        int updatedRows = jdbcTemplate.update(
                """
                UPDATE user_account
                SET role = 'ADMIN'
                WHERE username = ?
                """,
                username
        );

        assertThat(updatedRows).isEqualTo(1);
    }

    private MockHttpSession login(
            String username
    ) throws Exception {

        MvcResult result = mockMvc.perform(
                        formLogin(LOGIN_PATH)
                                .user(username)
                                .password(PASSWORD)
                )
                .andExpect(status().isOk())
                .andExpect(authenticated()
                        .withUsername(username))
                .andReturn();

        MockHttpSession session =
                (MockHttpSession) result
                        .getRequest()
                        .getSession(false);

        assertThat(session).isNotNull();

        return session;
    }

    private UsernamePasswordAuthenticationToken
    createAuthentication(
            String username,
            String... authorities
    ) {
        return UsernamePasswordAuthenticationToken.authenticated(
                username,
                null,
                Arrays.stream(authorities)
                        .map(SimpleGrantedAuthority::new)
                        .toList()
        );
    }
}
