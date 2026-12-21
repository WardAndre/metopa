package metopa.identity.internal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Base64;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityConfigurationTests {

    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        passwordEncoder =
                new SecurityConfiguration().passwordEncoder();
    }

    @Test
    void shouldUseArgon2idForNewPasswords() {
        String password = "SecurePassword2026!";

        String encodedPassword =
                passwordEncoder.encode(password);

        assertThat(encodedPassword)
                .startsWith("{argon2}$argon2id$");

        assertThat(encodedPassword)
                .isNotEqualTo(password);

        assertThat(
                passwordEncoder.matches(
                        password,
                        encodedPassword
                )
        ).isTrue();
    }

    @Test
    void shouldEncodeAndMatchPasswordWith128AsciiCharacters() {
        String password = "a".repeat(128);

        assertThat(password)
                .hasSize(128);

        assertThat(
                password.getBytes(StandardCharsets.UTF_8)
        ).hasSize(128);

        String encodedPassword =
                passwordEncoder.encode(password);

        assertThat(
                passwordEncoder.matches(
                        password,
                        encodedPassword
                )
        ).isTrue();
    }

    @Test
    void shouldEncodeAndMatchPasswordWith128MultibyteCharacters() {
        String password = "é".repeat(128);

        assertThat(password)
                .hasSize(128);

        assertThat(
                password.getBytes(StandardCharsets.UTF_8)
        ).hasSize(256);

        String encodedPassword =
                passwordEncoder.encode(password);

        assertThat(
                passwordEncoder.matches(
                        password,
                        encodedPassword
                )
        ).isTrue();
    }

    @Test
    void shouldDistinguishPasswordsThatDifferAfter72Bytes() {
        String commonPrefix = "a".repeat(72);

        String firstPassword =
                commonPrefix + "FirstPassword";

        String secondPassword =
                commonPrefix + "OtherPassword";

        String encodedPassword =
                passwordEncoder.encode(firstPassword);

        assertThat(
                passwordEncoder.matches(
                        firstPassword,
                        encodedPassword
                )
        ).isTrue();

        assertThat(
                passwordEncoder.matches(
                        secondPassword,
                        encodedPassword
                )
        ).isFalse();
    }

    @Test
    void shouldRejectIncorrectPassword() {
        String password = "SecurePassword2026!";

        String encodedPassword =
                passwordEncoder.encode(password);

        assertThat(
                passwordEncoder.matches(
                        "IncorrectPassword2026!",
                        encodedPassword
                )
        ).isFalse();
    }

    @Test
    void shouldPreservePasswordWithoutTrimmingOrNormalizing() {
        String password = "  SenhaSegura-é-2026!  ";

        String encodedPassword =
                passwordEncoder.encode(password);

        String normalizedPassword =
                Normalizer.normalize(
                        password,
                        Normalizer.Form.NFD
                );

        assertThat(normalizedPassword)
                .isNotEqualTo(password);

        assertThat(
                passwordEncoder.matches(
                        password,
                        encodedPassword
                )
        ).isTrue();

        assertThat(
                passwordEncoder.matches(
                        password.strip(),
                        encodedPassword
                )
        ).isFalse();

        assertThat(
                passwordEncoder.matches(
                        normalizedPassword,
                        encodedPassword
                )
        ).isFalse();
    }

    @Test
    void shouldGenerateDifferentHashesForSamePassword() {
        String password = "SecurePassword2026!";

        String firstEncodedPassword =
                passwordEncoder.encode(password);

        String secondEncodedPassword =
                passwordEncoder.encode(password);

        assertThat(firstEncodedPassword)
                .isNotEqualTo(secondEncodedPassword);

        assertThat(
                passwordEncoder.matches(
                        password,
                        firstEncodedPassword
                )
        ).isTrue();

        assertThat(
                passwordEncoder.matches(
                        password,
                        secondEncodedPassword
                )
        ).isTrue();
    }

    @Test
    void shouldMatchExistingBcryptPasswordHash() {
        String password = "LegacyPassword2026!";

        BCryptPasswordEncoder bcryptPasswordEncoder =
                new BCryptPasswordEncoder();

        String legacyHash =
                "{bcrypt}" + bcryptPasswordEncoder.encode(password);

        assertThat(
                passwordEncoder.matches(
                        password,
                        legacyHash
                )
        ).isTrue();

        assertThat(
                passwordEncoder.matches(
                        "IncorrectPassword2026!",
                        legacyHash
                )
        ).isFalse();
    }

    @Test
    void shouldGenerateHashCompatibleWithPasswordHashColumn() {
        String password = "SecurePassword2026!";

        String encodedPassword =
                passwordEncoder.encode(password);

        assertThat(encodedPassword)
                .isNotBlank();

        assertThat(encodedPassword.length())
                .isLessThanOrEqualTo(255);
    }

    @Test
    void shouldGenerateArgon2idHashWithConfiguredParameters() {
        String password = "SecurePassword2026!";

        String encodedPassword =
                passwordEncoder.encode(password);

        String[] parts =
                encodedPassword.split("\\$", -1);

        assertThat(parts)
                .hasSize(6);

        assertThat(parts[0])
                .isEqualTo("{argon2}");

        assertThat(parts[1])
                .isEqualTo("argon2id");

        assertThat(parts[2])
                .isEqualTo("v=19");

        assertThat(parts[3])
                .isEqualTo("m=19456,t=2,p=1");

        byte[] salt =
                Base64.getDecoder().decode(parts[4]);

        byte[] hash =
                Base64.getDecoder().decode(parts[5]);

        assertThat(salt)
                .hasSize(16);

        assertThat(hash)
                .hasSize(32);
    }
}