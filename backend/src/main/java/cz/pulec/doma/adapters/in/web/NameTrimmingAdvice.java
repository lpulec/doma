package cz.pulec.doma.adapters.in.web;

import cz.pulec.doma.adapters.in.web.api.model.CreateHouseholdRequest;
import cz.pulec.doma.adapters.in.web.api.model.MemberRequest;
import java.lang.reflect.Type;
import java.util.Optional;
import java.util.function.Consumer;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;

/** Trims names in requests before they are validated, as the API contract requires. */
@RestControllerAdvice
class NameTrimmingAdvice extends RequestBodyAdviceAdapter {

	@Override
	public boolean supports(MethodParameter parameter, Type targetType,
			Class<? extends HttpMessageConverter<?>> converterType) {
		return targetType == CreateHouseholdRequest.class || targetType == MemberRequest.class;
	}

	@Override
	public Object afterBodyRead(Object body, HttpInputMessage inputMessage, MethodParameter parameter,
			Type targetType, Class<? extends HttpMessageConverter<?>> converterType) {
		if (body instanceof CreateHouseholdRequest request) {
			trim(request.getName(), request::setName);
			trim(request.getFounderName(), request::setFounderName);
		} else if (body instanceof MemberRequest request) {
			trim(request.getName(), request::setName);
		}
		return body;
	}

	// A missing name stays missing, the validation refuses it.
	private static void trim(String name, Consumer<String> setter) {
		Optional.ofNullable(name).map(String::strip).ifPresent(setter);
	}

}
