package cz.pulec.doma.adapters.in.web.security;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import cz.pulec.doma.application.ports.in.SignInWithGoogleUseCase;
import cz.pulec.doma.domain.model.GoogleIdentity;
import cz.pulec.doma.domain.model.SignInRejectedException;
import cz.pulec.doma.domain.model.UserAccount;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;

class GoogleSignInSuccessHandlerTest {

	private final SignInWithGoogleUseCase signInWithGoogle = mock(SignInWithGoogleUseCase.class);
	private final AuthTokens authTokens = new AuthTokens(
			new SecretKeySpec("test-secret-with-at-least-32-bytes".getBytes(UTF_8), "HmacSHA256"), Clock.systemUTC());
	private final GoogleSignInSuccessHandler handler =
			new GoogleSignInSuccessHandler(signInWithGoogle, authTokens, true, "/sign-in?failed");

	@Test
	@DisplayName("The one where Google confirms Jana and she is signed in to her account.")
	void confirmedUserIsSignedIn() throws Exception {
		var account = new UserAccount(UUID.randomUUID(), "jana@example.com", "google-jana");
		given(signInWithGoogle.signIn(new GoogleIdentity("google-jana", "jana@example.com", true)))
				.willReturn(account);
		var response = new MockHttpServletResponse();

		handler.onAuthenticationSuccess(new MockHttpServletRequest(), response,
				googleUser(Map.of("sub", "google-jana", "email", "jana@example.com", "email_verified", true)));

		assertThat(response.getRedirectedUrl()).isEqualTo("/");
		var cookie = response.getCookie("DOMA_AUTH");
		assertThat(cookie).isNotNull();
		assertThat(authTokens.readUserId(cookie.getValue())).contains(account.id());
		assertThat(cookie.isHttpOnly()).isTrue();
		assertThat(cookie.getSecure()).isTrue();
		assertThat(cookie.getPath()).isEqualTo("/");
		assertThat(cookie.getMaxAge()).isEqualTo(Duration.ofDays(7).toSeconds());
		assertThat(cookie.getAttribute("SameSite")).isEqualTo("Lax");
	}

	@Test
	@DisplayName("The one where the sign-in is rejected and Jana goes to the configured page without being signed in.")
	void rejectedUserIsNotSignedIn() throws Exception {
		given(signInWithGoogle.signIn(new GoogleIdentity("google-jana", "jana@example.com", false)))
				.willThrow(new SignInRejectedException("Google has not verified the e-mail."));
		var response = new MockHttpServletResponse();

		handler.onAuthenticationSuccess(new MockHttpServletRequest(), response,
				googleUser(Map.of("sub", "google-jana", "email", "jana@example.com", "email_verified", false)));

		assertThat(response.getRedirectedUrl()).isEqualTo("/sign-in?failed");
		assertThat(response.getCookie("DOMA_AUTH")).isNull();
	}

	private static TestingAuthenticationToken googleUser(Map<String, Object> claims) {
		var now = Instant.now();
		var idToken = new OidcIdToken("id-token", now, now.plusSeconds(300), claims);
		return new TestingAuthenticationToken(new DefaultOidcUser(List.of(), idToken), null);
	}

}
