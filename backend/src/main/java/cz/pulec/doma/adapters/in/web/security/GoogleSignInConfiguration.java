package cz.pulec.doma.adapters.in.web.security;

import cz.pulec.doma.application.ports.in.SignInWithGoogleUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty("DOMA_GOOGLE_CLIENT_ID")
class GoogleSignInConfiguration {

	@Bean
	GoogleSignIn googleSignIn(ClientRegistrationRepository googleRegistration,
			SignInWithGoogleUseCase signInWithGoogle, AuthTokens authTokens, AuthSecret secret,
			Environment environment, @Value("${doma.auth.google-failure-url}") String failureUrl) {
		var secureCookies = !DevelopmentProfiles.areActive(environment);
		return new GoogleSignIn(
				new GoogleAuthorizationRequestResolver(googleRegistration),
				new AuthorizationRequestCookieRepository(secret.value(), secureCookies),
				new GoogleSignInSuccessHandler(signInWithGoogle, authTokens, secureCookies, failureUrl),
				redirectTo(failureUrl));
	}

	private static AuthenticationFailureHandler redirectTo(String url) {
		var handler = new SimpleUrlAuthenticationFailureHandler(url);
		// By default it would keep the reason of the failure in a server session.
		handler.setAllowSessionCreation(false);
		return handler;
	}

}
