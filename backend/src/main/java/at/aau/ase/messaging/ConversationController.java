package at.aau.ase.messaging;

import at.aau.ase.messaging.dto.ConversationResponse;
import at.aau.ase.messaging.dto.MessageResponse;
import at.aau.ase.messaging.dto.SendMessageRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Private conversations of the logged-in user.
 */
@RestController
@RequestMapping("/api/conversations")
@SecurityRequirement(name = "bearerAuth")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    /** Lists the conversations with their last message and the number of unread messages. */
    @GetMapping
    public List<ConversationResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return conversationService.getConversations(userId(jwt)).stream().map(ConversationResponse::from).toList();
    }

    /** Returns up to 50 messages, oldest first; "before" is a message id for loading older ones. */
    @GetMapping("/{id}/messages")
    public List<MessageResponse> messages(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                          @RequestParam(required = false) Long before) {
        return conversationService.getMessages(userId(jwt), id, before).stream().map(MessageResponse::from).toList();
    }

    /** Sends a message; the other participants receive it in real time over the WebSocket. */
    @PostMapping("/{id}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse send(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                @Valid @RequestBody SendMessageRequest request) {
        return MessageResponse.from(conversationService.sendMessage(userId(jwt), id, request.content()));
    }

    /** Marks the whole conversation as read. */
    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        conversationService.markRead(userId(jwt), id);
    }

    /** The JWT subject contains the user id. */
    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
