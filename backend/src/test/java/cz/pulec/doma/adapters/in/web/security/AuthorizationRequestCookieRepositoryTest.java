package cz.pulec.doma.adapters.in.web.security;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

class AuthorizationRequestCookieRepositoryTest {

	private static final byte[] SECRET = "test-secret-with-at-least-32-bytes".getBytes(UTF_8);

	@Test
	@DisplayName("The one where a sign-in started on one server is finished on another.")
	void signInStartedOnOneServerIsFinishedOnAnother() {
		var started = OAuth2AuthorizationRequest.authorizationCode()
				.authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
				.clientId("doma-client")
				.redirectUri("https://doma.example/api/auth/google/callback")
				.scopes(Set.of("openid", "email"))
				.state("state-1")
				.attributes(Map.of("registration_id", "google", "nonce", "nonce-1", "code_verifier", "verifier-1"))
				.build();
		var response = new MockHttpServletResponse();
		new AuthorizationRequestCookieRepository(SECRET, true)
				.saveAuthorizationRequest(started, new MockHttpServletRequest(), response);

		var cookie = response.getCookie(AuthorizationRequestCookieRepository.COOKIE_NAME);
		assertThat(cookie).isNotNull();
		assertThat(cookie.isHttpOnly()).isTrue();
		assertThat(cookie.getSecure()).isTrue();
		assertThat(cookie.getMaxAge()).isEqualTo(300);
		assertThat(cookie.getAttribute("SameSite")).isEqualTo("Lax");

		var callback = new MockHttpServletRequest();
		callback.setCookies(cookie);
		var finished = new AuthorizationRequestCookieRepository(SECRET, true)
				.removeAuthorizationRequest(callback, new MockHttpServletResponse());
		assertThat(finished).isNotNull();
		assertThat(finished.getClientId()).isEqualTo("doma-client");
		assertThat(finished.getRedirectUri()).isEqualTo("https://doma.example/api/auth/google/callback");
		assertThat(finished.getScopes()).containsExactlyInAnyOrder("openid", "email");
		assertThat(finished.getState()).isEqualTo("state-1");
		assertThat(finished.getAttributes()).isEqualTo(started.getAttributes());
	}

}
