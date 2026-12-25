package at.aau.ase.contact.dto;

import jakarta.validation.constraints.NotNull;

/** Id of the user who should receive the contact request. */
public record ContactRequest(@NotNull Long userId) {
}
