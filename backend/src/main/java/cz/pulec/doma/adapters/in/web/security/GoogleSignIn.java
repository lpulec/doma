package cz.pulec.doma.adapters.in.web.security;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

/** The steps of the Google sign-in. It exists only when Google is configured. */
record GoogleSignIn(GoogleAuthorizationRequestResolver start, AuthorizationRequestCookieRepository inProgress,
		GoogleSignInSuccessHandler success, AuthenticationFailureHandler failure) {

	void addTo(HttpSecurity http) {
		http.oauth2Login(login -> login
				.authorizationEndpoint(endpoint -> endpoint
						.authorizationRequestResolver(start)
						.authorizationRequestRepository(inProgress))
				.redirectionEndpoint(endpoint -> endpoint.baseUri(GoogleClientConfiguration.CALLBACK_PATH))
				.successHandler(success)
				.failureHandler(failure));
	}

}
