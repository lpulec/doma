package cz.pulec.doma.adapters.in.web;

import cz.pulec.doma.adapters.in.web.api.model.CreateHouseholdRequest;
import cz.pulec.doma.adapters.in.web.api.model.MemberRequest;
import cz.pulec.doma.adapters.in.web.api.model.RecipeRequest;
import java.lang.reflect.Type;
import java.util.Optional;
import java.util.function.Consumer;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;

/** Trims texts in requests before they are validated, as the API contract requires. */
@RestControllerAdvice
class NameTrimmingAdvice extends RequestBodyAdviceAdapter {

	@Override
	public boolean supports(MethodParameter parameter, Type targetType,
			Class<? extends HttpMessageConverter<?>> converterType) {
		return targetType == CreateHouseholdRequest.class || targetType == MemberRequest.class
				|| targetType == RecipeRequest.class;
	}

	@Override
	public Object afterBodyRead(Object body, HttpInputMessage inputMessage, MethodParameter parameter,
			Type targetType, Class<? extends HttpMessageConverter<?>> converterType) {
		if (body instanceof CreateHouseholdRequest request) {
			trim(request.getName(), request::setName);
			trim(request.getFounderName(), request::setFounderName);
		} else if (body instanceof MemberRequest request) {
			trim(request.getName(), request::setName);
		} else if (body instanceof RecipeRequest request) {
			trimRecipe(request);
		}
		return body;
	}

	private static void trimRecipe(RecipeRequest request) {
		trim(request.getName(), request::setName);
		Optional.ofNullable(request.getLabels()).ifPresent(labels -> labels.replaceAll(NameTrimmingAdvice::stripped));
		Optional.ofNullable(request.getIngredients()).ifPresent(ingredients -> ingredients.forEach(
				ingredient -> trim(ingredient.getName(), ingredient::setName)));
		request.setInstructions(trimmedOrMissing(request.getInstructions()));
		request.setNotes(trimmedOrMissing(request.getNotes()));
	}

	// A missing name stays missing, the validation refuses it.
	private static void trim(String name, Consumer<String> setter) {
		Optional.ofNullable(name).map(String::strip).ifPresent(setter);
	}

	// A list in a request may hold a null element, it is left as it is.
	private static String stripped(String text) {
		return Optional.ofNullable(text).map(String::strip).orElse(null);
	}

	// An empty optional text is the same as none. The generated request model holds that as null.
	private static String trimmedOrMissing(String text) {
		return Optional.ofNullable(text).map(String::strip).filter(stripped -> !stripped.isEmpty()).orElse(null);
	}

}
