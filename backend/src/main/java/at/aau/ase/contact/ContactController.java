package at.aau.ase.contact;

import at.aau.ase.contact.dto.ContactRequest;
import at.aau.ase.contact.dto.ContactResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Contacts and contact requests of the logged-in user.
 */
@RestController
@RequestMapping("/api/contacts")
@SecurityRequirement(name = "bearerAuth")
public class ContactController {

    private final ContactService contactService;

    public ContactController(ContactService contactService) {
        this.contactService = contactService;
    }

    /** Lists accepted contacts and open requests. */
    @GetMapping
    public List<ContactResponse> list(@AuthenticationPrincipal Jwt jwt) {
        Long userId = userId(jwt);
        return contactService.getContacts(userId).stream()
                .map(contact -> ContactResponse.from(contact, userId))
                .toList();
    }

    /** Sends a contact request. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContactResponse request(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ContactRequest request) {
        Long userId = userId(jwt);
        return ContactResponse.from(contactService.request(userId, request.userId()), userId);
    }

    /** Accepts a received request. */
    @PostMapping("/{id}/accept")
    public ContactResponse accept(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        Long userId = userId(jwt);
        return ContactResponse.from(contactService.accept(userId, id), userId);
    }

    /** Declines a received request or withdraws a sent one. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRequest(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        contactService.deleteRequest(userId(jwt), id);
    }

    /** The JWT subject contains the user id. */
    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
