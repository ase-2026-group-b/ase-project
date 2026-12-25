package at.aau.ase.user;

import at.aau.ase.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final JwtService jwtService = mock(JwtService.class);
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, passwordEncoder, jwtService);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void registerStoresPasswordOnlyAsHash() {
        User user = userService.register("anna@example.com", "secret-password", "Anna", "Muster");

        assertThat(user.getPasswordHash()).isNotEqualTo("secret-password");
        assertThat(passwordEncoder.matches("secret-password", user.getPasswordHash())).isTrue();
    }

    @Test
    void registerNormalizesEmail() {
        User user = userService.register("  Anna@Example.COM ", "secret-password", "Anna", "Muster");

        assertThat(user.getEmail()).isEqualTo("anna@example.com");
    }

    @Test
    void registerRejectsAlreadyUsedEmail() {
        when(userRepository.existsByEmail("anna@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.register("anna@example.com", "secret-password", "Anna", "Muster"))
                .isInstanceOf(EmailAlreadyUsedException.class);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void loginReturnsTokenForCorrectPassword() {
        User anna = existingUser("anna@example.com", "secret-password");
        when(jwtService.createToken(anna)).thenReturn("token-for-anna");

        String token = userService.login("anna@example.com", "secret-password");

        assertThat(token).isEqualTo("token-for-anna");
    }

    @Test
    void loginRejectsWrongPassword() {
        existingUser("anna@example.com", "secret-password");

        assertThatThrownBy(() -> userService.login("anna@example.com", "wrong-password"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void loginRejectsUnknownEmail() {
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.login("unknown@example.com", "secret-password"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void searchIgnoresTooShortQueries() {
        assertThat(userService.search(1L, " a ")).isEmpty();
        verify(userRepository, never()).searchByName(any(), any(), any());
    }

    private User existingUser(String email, String password) {
        User user = new User(email, passwordEncoder.encode(password), "Anna", "Muster");
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        return user;
    }
}
