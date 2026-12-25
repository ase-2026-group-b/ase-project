package at.aau.ase.common;

import at.aau.ase.contact.ContactAlreadyExistsException;
import at.aau.ase.contact.ContactNotFoundException;
import at.aau.ase.contact.InvalidContactRequestException;
import at.aau.ase.messaging.ConversationNotFoundException;
import at.aau.ase.user.EmailAlreadyUsedException;
import at.aau.ase.user.InvalidCredentialsException;
import at.aau.ase.user.UserNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Translates business exceptions into HTTP error responses (RFC 9457 problem details).
 * Validation errors (400) are already handled by Spring.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(EmailAlreadyUsedException.class)
    public ProblemDetail handleEmailAlreadyUsed(EmailAlreadyUsedException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Email is already registered");
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ProblemDetail handleInvalidCredentials(InvalidCredentialsException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, exception.getMessage());
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ProblemDetail handleUserNotFound(UserNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    /** Also used when the resource exists but belongs to other users, so its existence is not revealed. */
    @ExceptionHandler({ContactNotFoundException.class, ConversationNotFoundException.class})
    public ProblemDetail handleNotFound(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(ContactAlreadyExistsException.class)
    public ProblemDetail handleContactAlreadyExists(ContactAlreadyExistsException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(InvalidContactRequestException.class)
    public ProblemDetail handleInvalidContactRequest(InvalidContactRequestException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }
}
