package metopa.identity.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(WebSecurityAuthorizationTests.AdminProbeController.class)
class WebSecurityAuthorizationTests {

    private static final String ADMIN_PATH =
            "/api/admin/_authorization-probe";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldRejectUnauthenticatedAdminRequest()
            throws Exception {

        mockMvc.perform(get(ADMIN_PATH))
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
                        ));
    }

    @Test
    void shouldRejectRegularUserFromAdminEndpoint()
            throws Exception {

        assertForbidden(
                mockMvc.perform(
                        get(ADMIN_PATH)
                                .with(user("reader")
                                        .roles("USER"))
                )
        );
    }

    @Test
    void shouldAllowAdminToAccessAdminEndpoint()
            throws Exception {

        mockMvc.perform(
                        get(ADMIN_PATH)
                                .with(user("admin")
                                        .roles("USER", "ADMIN"))
                )
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldRequireCsrfForAdminWriteOperation()
            throws Exception {

        assertForbidden(
                mockMvc.perform(
                        post(ADMIN_PATH)
                                .with(user("admin")
                                        .roles("USER", "ADMIN"))
                )
        );
    }

    @Test
    void shouldRejectRegularUserFromAdminWriteOperation()
            throws Exception {

        assertForbidden(
                mockMvc.perform(
                        post(ADMIN_PATH)
                                .with(user("reader")
                                        .roles("USER"))
                                .with(csrf())
                )
        );
    }

    @Test
    void shouldAllowAdminWriteOperationWithCsrf()
            throws Exception {

        mockMvc.perform(
                        post(ADMIN_PATH)
                                .with(user("admin")
                                        .roles("USER", "ADMIN"))
                                .with(csrf())
                )
                .andExpect(status().isNoContent());
    }

    private void assertForbidden(ResultActions result)
            throws Exception {

        result
                .andExpect(status().isForbidden())
                .andExpect(content()
                        .contentTypeCompatibleWith(
                                MediaType.APPLICATION_PROBLEM_JSON
                        ))
                .andExpect(jsonPath("$.title")
                        .value("Access denied"))
                .andExpect(jsonPath("$.status")
                        .value(403))
                .andExpect(jsonPath("$.detail")
                        .value(
                                "Access to this resource is denied."
                        ));
    }

    @RestController
    static class AdminProbeController {

        @GetMapping(ADMIN_PATH)
        @ResponseStatus(HttpStatus.NO_CONTENT)
        void read() {
        }

        @PostMapping(ADMIN_PATH)
        @ResponseStatus(HttpStatus.NO_CONTENT)
        void write() {
        }
    }
}
