package metopa.identity.web;

import java.util.List;

public record CurrentUserResponse(
        String username,
        List<String> roles
) {
}
