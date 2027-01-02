package cz.pulec.doma.adapters.in.web;

import cz.pulec.doma.adapters.in.web.api.model.FieldError;
import cz.pulec.doma.adapters.in.web.api.model.FieldErrorCode;
import cz.pulec.doma.adapters.in.web.api.model.ProblemCode;
import cz.pulec.doma.domain.model.AccountNotFoundException;
import cz.pulec.doma.domain.model.AdministratorRequiredException;
import cz.pulec.doma.domain.model.AlreadyInHouseholdException;
import cz.pulec.doma.domain.model.ChildCannotBeAdministratorException;
import cz.pulec.doma.domain.model.ConcurrentChangeException;
import cz.pulec.doma.domain.model.EmailAlreadyUsedException;
import cz.pulec.doma.domain.model.EmailRequiredException;
import cz.pulec.doma.domain.model.InvalidIngredientException;
import cz.pulec.doma.domain.model.InvalidItemException;
import cz.pulec.doma.domain.model.LastAdministratorException;
import cz.pulec.doma.domain.model.MealPlanChangeForbiddenException;
import cz.pulec.doma.domain.model.NotFoundException;
import cz.pulec.doma.domain.model.RecipeChangeForbiddenException;
import cz.pulec.doma.domain.model.RecipeDeletedException;
import cz.pulec.doma.domain.model.ShoppingListTooLargeException;
import cz.pulec.doma.domain.model.UnavailableMealPlanException;
import cz.pulec.doma.domain.model.UnavailableRecipeException;
import java.util.Collection;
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

	@ExceptionHandler(NotFoundException.class)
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

	@ExceptionHandler(ConcurrentChangeException.class)
	ProblemDetail concurrentChange() {
		return Problems.of(HttpStatus.CONFLICT, ProblemCode.CONCURRENT_CHANGE);
	}

	@ExceptionHandler({AdministratorRequiredException.class, RecipeChangeForbiddenException.class,
			MealPlanChangeForbiddenException.class})
	ProblemDetail forbidden() {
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

	@ExceptionHandler(InvalidIngredientException.class)
	ProblemDetail invalidIngredient(InvalidIngredientException exception) {
		var field = "ingredients[%d].%s".formatted(exception.index(), exception.property());
		return validationFailed(List.of(new FieldError(field, FieldErrorCode.INVALID)));
	}

	@ExceptionHandler(InvalidItemException.class)
	ProblemDetail invalidItem(InvalidItemException exception) {
		var field = "items[%d].%s".formatted(exception.index(), exception.property());
		return validationFailed(List.of(new FieldError(field, FieldErrorCode.INVALID)));
	}

	@ExceptionHandler(UnavailableRecipeException.class)
	ProblemDetail unavailableRecipe(UnavailableRecipeException exception) {
		return invalidAt("recipeIds", exception.index());
	}

	@ExceptionHandler(ShoppingListTooLargeException.class)
	ProblemDetail shoppingListTooLarge(ShoppingListTooLargeException exception) {
		var field = switch (exception.source()) {
			case RECIPES -> "recipeIds";
			case MEAL_PLANS -> "mealPlanIds";
		};
		return validationFailed(List.of(new FieldError(field, FieldErrorCode.INVALID)));
	}

	@ExceptionHandler(RecipeDeletedException.class)
	ProblemDetail recipeDeleted() {
		return validationFailed(List.of(new FieldError("recipeIds", FieldErrorCode.INVALID)));
	}

	@ExceptionHandler(UnavailableMealPlanException.class)
	ProblemDetail unavailableMealPlan(UnavailableMealPlanException exception) {
		return invalidAt("mealPlanIds", exception.index());
	}

	@ExceptionHandler(InvalidPageSizeException.class)
	ProblemDetail invalidPageSize() {
		return validationFailed(List.of(new FieldError("size", FieldErrorCode.INVALID)));
	}

	private static ProblemDetail invalidAt(String field, int index) {
		return validationFailed(List.of(new FieldError("%s[%d]".formatted(field, index), FieldErrorCode.INVALID)));
	}

	private static ProblemDetail validationFailed(List<FieldError> errors) {
		var problem = Problems.of(HttpStatus.BAD_REQUEST, ProblemCode.VALIDATION_FAILED);
		problem.setProperty("errors", errors);
		return problem;
	}

	// An empty text or list breaks the same @Size rule as a too long one, so the missing value is decided first.
	private static FieldErrorCode codeOf(String brokenRule, Object rejectedValue) {
		if (isMissing(rejectedValue)) {
			return FieldErrorCode.REQUIRED;
		}
		return switch (brokenRule) {
			case "Size" -> FieldErrorCode.TOO_LONG;
			case "Email" -> FieldErrorCode.INVALID_EMAIL;
			default -> FieldErrorCode.INVALID;
		};
	}

	private static boolean isMissing(Object value) {
		return value == null || "".equals(value) || value instanceof Collection<?> items && items.isEmpty();
	}

}
