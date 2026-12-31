package cz.pulec.doma.adapters.in.web.security;

import cz.pulec.doma.application.ports.in.SignInWithGoogleUseCase;
import cz.pulec.doma.domain.model.GoogleIdentity;
import cz.pulec.doma.domain.model.SignInRejectedException;
import cz.pulec.doma.domain.model.UserAccount;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

/** Google has confirmed who the person is. Finds their account and signs them in to it. */
class GoogleSignInSuccessHandler implements AuthenticationSuccessHandler {

	private final SignInWithGoogleUseCase signInWithGoogle;
	private final AuthTokens authTokens;
	private final boolean secureCookie;
	private final String failureUrl;

	GoogleSignInSuccessHandler(SignInWithGoogleUseCase signInWithGoogle, AuthTokens authTokens, boolean secureCookie,
			String failureUrl) {
		this.signInWithGoogle = Objects.requireNonNull(signInWithGoogle, "signInWithGoogle");
		this.authTokens = Objects.requireNonNull(authTokens, "authTokens");
		this.secureCookie = secureCookie;
		this.failureUrl = Objects.requireNonNull(failureUrl, "failureUrl");
	}

	@Override
	public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
			Authentication authentication) throws IOException {
		UserAccount account;
		try {
			account = signInWithGoogle.signIn(toIdentity((OidcUser) authentication.getPrincipal()));
		} catch (SignInRejectedException e) {
			response.sendRedirect(failureUrl);
			return;
		}
		response.addCookie(SignInCookies.create(SignInCookies.AUTH_COOKIE, authTokens.issue(account.id()), "/",
				AuthTokens.VALIDITY, secureCookie));
		response.sendRedirect("/");
	}

	private static GoogleIdentity toIdentity(OidcUser user) {
		// Google may leave the claim out, which does not prove anything.
		var emailVerified = Boolean.TRUE.equals(user.getEmailVerified());
		return new GoogleIdentity(user.getSubject(), user.getEmail(), emailVerified);
	}

}
