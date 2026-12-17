package at.aau.ase.security;

import at.aau.ase.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private final SecurityConfig securityConfig = new SecurityConfig("test-secret-with-at-least-32-bytes-length");
    private final JwtDecoder jwtDecoder = securityConfig.jwtDecoder();
    private final JwtService jwtService = new JwtService(securityConfig.jwtEncoder(), Duration.ofHours(1));

    @Test
    void tokenContainsUserIdAsSubject() {
        String token = jwtService.createToken(userWithId(42L));

        Jwt jwt = jwtDecoder.decode(token);
        assertThat(jwt.getSubject()).isEqualTo("42");
    }

    @Test
    void tokenExpiresAfterConfiguredLifetime() {
        String token = jwtService.createToken(userWithId(42L));

        Jwt jwt = jwtDecoder.decode(token);
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofHours(1));
    }

    private User userWithId(Long id) {
        User user = new User("anna@example.com", "hash", "Anna", "Muster");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
