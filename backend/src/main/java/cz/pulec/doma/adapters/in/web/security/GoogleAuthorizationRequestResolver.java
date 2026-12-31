package cz.pulec.doma.adapters.in.web.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

/**
 * Starts the sign-in only at the Google address. The default resolver would take every /api/auth/{name} for a
 * sign-in provider, including /api/auth/methods and /api/auth/login.
 */
class GoogleAuthorizationRequestResolver implements OAuth2AuthorizationRequestResolver {

	private final RequestMatcher signInRequest =
			PathPatternRequestMatcher.withDefaults().matcher(GoogleClientConfiguration.SIGN_IN_PATH);
	private final OAuth2AuthorizationRequestResolver delegate;

	GoogleAuthorizationRequestResolver(ClientRegistrationRepository clientRegistrations) {
		delegate = new DefaultOAuth2AuthorizationRequestResolver(clientRegistrations);
	}

	/** Returns null for other requests, as the interface requires. */
	@Override
	public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
		return signInRequest.matches(request) ? resolve(request, GoogleClientConfiguration.REGISTRATION_ID) : null;
	}

	@Override
	public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String registrationId) {
		return delegate.resolve(request, registrationId);
	}

}
