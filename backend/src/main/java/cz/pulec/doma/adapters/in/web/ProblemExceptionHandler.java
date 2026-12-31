package cz.pulec.doma.adapters.in.web;

import cz.pulec.doma.adapters.in.web.api.model.FieldError;
import cz.pulec.doma.adapters.in.web.api.model.FieldErrorCode;
import cz.pulec.doma.adapters.in.web.api.model.ProblemCode;
import cz.pulec.doma.domain.model.AccountNotFoundException;
import cz.pulec.doma.domain.model.AdministratorRequiredException;
import cz.pulec.doma.domain.model.AlreadyInHouseholdException;
import cz.pulec.doma.domain.model.ChildCannotBeAdministratorException;
import cz.pulec.doma.domain.model.EmailAlreadyUsedException;
import cz.pulec.doma.domain.model.EmailRequiredException;
import cz.pulec.doma.domain.model.HouseholdNotFoundException;
import cz.pulec.doma.domain.model.InvitationNotFoundException;
import cz.pulec.doma.domain.model.LastAdministratorException;
import cz.pulec.doma.domain.model.MemberNotFoundException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Turns exceptions from controllers into the errors of the API contract. */
@RestControllerAdvice
class ProblemExceptionHandler {

	/** The same 401 as without the sign-in cookie, the user has to sign in again. */
	@ExceptionHandler(AccountNotFoundException.class)
	ProblemDetail accountNotFound() {
		return Problems.of(HttpStatus.UNAUTHORIZED, ProblemCode.UNAUTHENTICATED);
	}

	@ExceptionHandler({HouseholdNotFoundException.class, InvitationNotFoundException.class,
			MemberNotFoundException.class})
	ProblemDetail notFound() {
		return Problems.of(HttpStatus.NOT_FOUND, ProblemCode.NOT_FOUND);
	}

	@ExceptionHandler(AlreadyInHouseholdException.class)
	ProblemDetail alreadyInHousehold() {
		return Problems.of(HttpStatus.CONFLICT, ProblemCode.ALREADY_IN_HOUSEHOLD);
	}

	@ExceptionHandler(EmailAlreadyUsedException.class)
	ProblemDetail emailAlreadyUsed() {
		return Problems.of(HttpStatus.CONFLICT, ProblemCode.EMAIL_ALREADY_USED);
	}

	@ExceptionHandler(LastAdministratorException.class)
	ProblemDetail lastAdministrator() {
		return Problems.of(HttpStatus.CONFLICT, ProblemCode.LAST_ADMIN);
	}

	@ExceptionHandler(AdministratorRequiredException.class)
	ProblemDetail administratorRequired() {
		return Problems.of(HttpStatus.FORBIDDEN, ProblemCode.FORBIDDEN);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ProblemDetail validationFailed(MethodArgumentNotValidException exception) {
		return validationFailed(exception.getFieldErrors().stream()
				.map(error -> new FieldError(error.getField(), codeOf(error.getCode(), error.getRejectedValue())))
				.toList());
	}

	@ExceptionHandler(EmailRequiredException.class)
	ProblemDetail emailRequired() {
		return validationFailed(List.of(new FieldError("email", FieldErrorCode.REQUIRED)));
	}

	@ExceptionHandler(ChildCannotBeAdministratorException.class)
	ProblemDetail childCannotBeAdministrator() {
		return validationFailed(List.of(new FieldError("role", FieldErrorCode.CHILD_CANNOT_BE_ADMIN)));
	}

	private static ProblemDetail validationFailed(List<FieldError> errors) {
		var problem = Problems.of(HttpStatus.BAD_REQUEST, ProblemCode.VALIDATION_FAILED);
		problem.setProperty("errors", errors);
		return problem;
	}

	// An empty text breaks the same @Size rule as a too long one, so the missing value is decided first.
	private static FieldErrorCode codeOf(String brokenRule, Object rejectedValue) {
		if (rejectedValue == null || "".equals(rejectedValue)) {
			return FieldErrorCode.REQUIRED;
		}
		return switch (brokenRule) {
			case "Size" -> FieldErrorCode.TOO_LONG;
			case "Email" -> FieldErrorCode.INVALID_EMAIL;
			default -> FieldErrorCode.INVALID;
		};
	}

}
