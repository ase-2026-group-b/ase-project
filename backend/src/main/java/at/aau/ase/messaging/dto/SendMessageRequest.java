package at.aau.ase.messaging.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Text of a new message; the limit matches the database column. */
public record SendMessageRequest(@NotBlank @Size(max = 4000) String content) {
}
