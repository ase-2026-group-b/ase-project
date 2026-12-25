package at.aau.ase.user.dto;

import at.aau.ase.user.User;

/**
 * What other users may see of an account. The email address is private and therefore left out.
 */
public record PersonResponse(Long id, String firstName, String lastName) {

    public static PersonResponse from(User user) {
        return new PersonResponse(user.getId(), user.getFirstName(), user.getLastName());
    }
}
