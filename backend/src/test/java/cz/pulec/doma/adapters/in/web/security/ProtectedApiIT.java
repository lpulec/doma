package cz.pulec.doma.adapters.in.web.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.web.context.HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY;

import cz.pulec.doma.TestcontainersConfiguration;
import cz.pulec.doma.application.ports.out.UserAccountPort;
import cz.pulec.doma.domain.model.UserAccount;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest(properties = {"DOMA_GOOGLE_CLIENT_ID=doma-client", "DOMA_GOOGLE_CLIENT_SECRET=doma-secret"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class ProtectedApiIT {

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private UserAccountPort userAccountPort;

	@Autowired
	private AuthTokens authTokens;

	@Test
	@DisplayName("The one where a person without the sign-in cookie is not signed in, even with a server session left "
			+ "by a rejected Google sign-in.")
	void serverSessionDoesNotSignIn() {
		var session = new MockHttpSession();
		session.setAttribute(SPRING_SECURITY_CONTEXT_KEY,
				new SecurityContextImpl(new TestingAuthenticationToken("google-rejected", null, "ROLE_USER")));

		var response = mvc.get().uri("/api/me").session(session).exchange();

		assertUnauthenticated(response);
	}

	@Test
	@DisplayName("The one where Jana has a valid sign-in cookie and sees her account without a household.")
	void signInCookieIdentifiesUser() {
		var account = new UserAccount(UUID.randomUUID(), "jana@example.com", "google-jana");
		userAccountPort.save(account);

		var response = mvc.get().uri("/api/me")
				.cookie(new Cookie("DOMA_AUTH", authTokens.issue(account.id())))
				.exchange();

		assertThat(response).hasStatus(HttpStatus.OK);
		assertThat(response).bodyJson().isStrictlyEqualTo("""
				{"email":"jana@example.com","memberships":[],"invitations":[]}""");
	}

	@Test
	@DisplayName("The one where the sign-in cookie is still valid but the account no longer exists.")
	void cookieOfDeletedAccountDoesNotSignIn() {
		var response = mvc.get().uri("/api/me")
				.cookie(new Cookie("DOMA_AUTH", authTokens.issue(UUID.randomUUID())))
				.exchange();

		assertUnauthenticated(response);
	}

	@Test
	@DisplayName("The one where the FE gets the CSRF token from its first request.")
	void firstRequestSetsCsrfCookie() {
		var response = mvc.get().uri("/api/auth/methods").exchange();

		assertThat(response).cookies().containsCookie("XSRF-TOKEN");
		var cookie = response.getResponse().getCookie("XSRF-TOKEN");
		assertThat(cookie.getValue()).isNotBlank();
		assertThat(cookie.getPath()).isEqualTo("/");
		// JavaScript has to read the token to send it back in a header.
		assertThat(cookie.isHttpOnly()).isFalse();
	}

	@Test
	@DisplayName("The one where a change without the CSRF token is refused.")
	void changeWithoutCsrfTokenIsForbidden() {
		var response = mvc.post().uri("/api/auth/logout").exchange();

		assertThat(response).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(response).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(response).bodyJson().isStrictlyEqualTo("""
				{"title":"Forbidden","status":403,"code":"FORBIDDEN"}""");
	}

	@ParameterizedTest(name = "{0} {1}")
	@CsvSource({
			"POST, /api/households/{id}/recipes",
			"PUT, /api/households/{id}/recipes/{id}",
			"DELETE, /api/households/{id}/recipes/{id}",
			"PUT, /api/households/{id}/recipes/{id}/rating"})
	@DisplayName("The one where a signed-in user changes a recipe without the CSRF token and is refused.")
	void recipeChangeWithoutCsrfTokenIsForbidden(HttpMethod method, String path) {
		var account = new UserAccount(UUID.randomUUID(), UUID.randomUUID() + "@example.com",
				UUID.randomUUID().toString());
		userAccountPort.save(account);

		// Without membership of the household the request would get 404 if it passed the CSRF check.
		var response = mvc.method(method).uri(path.replace("{id}", UUID.randomUUID().toString()))
				.cookie(new Cookie("DOMA_AUTH", authTokens.issue(account.id())))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}")
				.exchange();

		assertThat(response).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(response).bodyJson().extractingPath("$.code").isEqualTo("FORBIDDEN");
	}

	private static void assertUnauthenticated(MvcTestResult response) {
		assertThat(response).hasStatus(HttpStatus.UNAUTHORIZED);
		assertThat(response).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(response).bodyJson().isStrictlyEqualTo("""
				{"title":"Unauthorized","status":401,"code":"UNAUTHENTICATED"}""");
	}

}
