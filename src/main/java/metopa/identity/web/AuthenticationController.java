package metopa.identity.web;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
class AuthenticationController {

    @GetMapping("/me")
    CurrentUserResponse currentUser(Authentication authentication) {

        return new CurrentUserResponse(
                authentication.getName(),
                resolveRoles(authentication)
        );
    }

    private static List<String> resolveRoles(
            Authentication authentication
    ) {
        Set<String> authorities =
                authentication.getAuthorities()
                        .stream()
                        .map(GrantedAuthority::getAuthority)
                        .collect(Collectors.toSet());

        return List.of("USER", "ADMIN")
                .stream()
                .filter(role ->
                        authorities.contains("ROLE_" + role)
                )
                .toList();
    }
}
