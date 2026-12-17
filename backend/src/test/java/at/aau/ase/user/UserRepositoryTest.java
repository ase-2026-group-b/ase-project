package at.aau.ase.user;

import at.aau.ase.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void findByEmailReturnsSavedUser() {
        userRepository.save(new User("anna@example.com", "hash", "Anna", "Muster"));

        assertThat(userRepository.findByEmail("anna@example.com"))
                .hasValueSatisfying(user -> assertThat(user.getFirstName()).isEqualTo("Anna"));
    }

    @Test
    void emailMustBeUnique() {
        userRepository.saveAndFlush(new User("anna@example.com", "hash", "Anna", "Muster"));

        assertThatThrownBy(() -> userRepository.saveAndFlush(new User("anna@example.com", "hash", "Other", "Person")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
