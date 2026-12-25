package at.aau.ase.messaging;

import at.aau.ase.TestcontainersConfiguration;
import at.aau.ase.notification.Notification;
import at.aau.ase.notification.NotificationService;
import at.aau.ase.user.User;
import at.aau.ase.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifies that conversations also work for more than two people, which is what the future
 * application feature needs for an applicant and a recruiting team.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class ConversationServiceTest {

    @Autowired
    private ConversationService conversationService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void wholeRecruitingTeamCanTakePartButNobodyElse() {
        User applicant = user("applicant");
        User recruiter = user("recruiter");
        User secondRecruiter = user("second-recruiter");
        User outsider = user("outsider");
        Long id = conversationService.create(List.of(applicant, recruiter, secondRecruiter)).getId();

        conversationService.sendMessage(applicant.getId(), id, "I have a question");
        conversationService.sendMessage(recruiter.getId(), id, "Go ahead");

        assertThat(conversationService.getMessages(secondRecruiter.getId(), id, null))
                .extracting(Message::getContent)
                .containsExactly("I have a question", "Go ahead");
        assertThat(notificationService.getNotifications(secondRecruiter.getId()))
                .extracting(Notification::getText)
                .containsExactly("New message from recruiter Test");
        assertThatThrownBy(() -> conversationService.getMessages(outsider.getId(), id, null))
                .isInstanceOf(ConversationNotFoundException.class);
    }

    private User user(String name) {
        return userRepository.save(new User(name + "@messaging.example.com", "hash", name, "Test"));
    }
}
