package at.aau.ase.user;

import at.aau.ase.user.dto.PersonResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Finds other users by name, e.g. to send them a contact request.
 */
@RestController
@RequestMapping("/api/users")
@SecurityRequirement(name = "bearerAuth")
public class UserSearchController {

    private final UserService userService;

    public UserSearchController(UserService userService) {
        this.userService = userService;
    }

    /** Returns users whose name contains the query, without the logged-in user. */
    @GetMapping
    public List<PersonResponse> search(@AuthenticationPrincipal Jwt jwt, @RequestParam String query) {
        return userService.search(Long.valueOf(jwt.getSubject()), query).stream()
                .map(PersonResponse::from)
                .toList();
    }
}
