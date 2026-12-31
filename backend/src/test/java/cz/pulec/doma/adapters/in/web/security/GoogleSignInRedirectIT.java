package cz.pulec.doma.adapters.in.web.security;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import cz.pulec.doma.TestcontainersConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

@SpringBootTest(properties = {"DOMA_GOOGLE_CLIENT_ID=doma-client", "DOMA_GOOGLE_CLIENT_SECRET=doma-secret"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class GoogleSignInRedirectIT {

	@Autowired
	private MockMvcTester mvc;

	@Test
	@DisplayName("The one where Jana chooses Google and is redirected to the Google sign-in page.")
	void redirectsToGoogle() {
		var response = mvc.get().uri("/api/auth/google").exchange();

		assertThat(response).hasStatus(HttpStatus.FOUND);
		var location = UriComponentsBuilder.fromUriString(response.getResponse().getRedirectedUrl()).build();
		assertThat(location.getHost()).isEqualTo("accounts.google.com");
		var query = location.getQueryParams();
		assertThat(query.getFirst("client_id")).isEqualTo("doma-client");
		assertThat(query.getFirst("redirect_uri")).isEqualTo("http://localhost/api/auth/google/callback");
		assertThat(query.getFirst("state")).isNotBlank();
		assertThat(query.getFirst("nonce")).isNotBlank();
	}

	@Test
	@DisplayName("The one where Jana cancels the sign-in at Google and returns to the sign-in page.")
	void cancelledSignInReturnsToSignInPage() {
		var start = mvc.get().uri("/api/auth/google").exchange().getResponse();
		var state = UriComponentsBuilder.fromUriString(start.getRedirectedUrl()).build().getQueryParams()
				.getFirst("state");

		var response = mvc.get().uri("/api/auth/google/callback")
				.queryParam("error", "access_denied")
				.queryParam("state", UriUtils.decode(state, UTF_8))
				.cookie(start.getCookies())
				.exchange();

		assertThat(response).hasStatus(HttpStatus.FOUND);
		assertThat(response).hasRedirectedUrl("/prihlaseni?chyba=google");
		assertThat(response).cookies().doesNotContainCookie("DOMA_AUTH");
		assertThat(response.getRequest().getSession(false)).isNull();
	}

}
