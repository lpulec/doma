package cz.pulec.doma;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

/** What the acceptance tests need to sign members in and to put a household together. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
abstract class HouseholdAcceptanceTest {

	private static final FakeGoogle GOOGLE = new FakeGoogle();
	private static final String AUTH_COOKIE = "DOMA_AUTH";

	@Autowired
	protected MockMvc mockMvc;

	@DynamicPropertySource
	static void googleProperties(DynamicPropertyRegistry registry) {
		registry.add("DOMA_GOOGLE_CLIENT_ID", () -> FakeGoogle.CLIENT_ID);
		registry.add("DOMA_GOOGLE_CLIENT_SECRET", () -> "doma-test-secret");
		var provider = "spring.security.oauth2.client.provider.google.";
		registry.add(provider + "authorization-uri", () -> GOOGLE.url("/authorize"));
		registry.add(provider + "token-uri", () -> GOOGLE.url("/token"));
		registry.add(provider + "jwk-set-uri", () -> GOOGLE.url("/jwks"));
		registry.add(provider + "user-info-uri", () -> GOOGLE.url("/userinfo"));
	}

	/** Returns the ID of the household. */
	protected String createNovakovi(Cookie petra) throws Exception {
		return createdId(postJson(petra, "/api/households", """
				{"name":"Novákovi","founderName":"Petra"}"""));
	}

	protected void invite(Cookie petra, String householdId, String name, String email) throws Exception {
		createdId(postJson(petra, "/api/households/" + householdId + "/members", """
				{"name":"%s","type":"ADULT","role":"MEMBER","email":"%s"}""".formatted(name, email)));
	}

	protected void acceptInvitation(Cookie signIn) throws Exception {
		var currentUser = mockMvc.perform(get("/api/me").cookie(signIn))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		String invitationId = JsonPath.read(currentUser, "$.invitations[0].id");
		postJson(signIn, "/api/invitations/" + invitationId + "/accept", "").andExpect(status().isOk());
	}

	protected String createdId(ResultActions response) throws Exception {
		var created = response.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.read(created, "$.id");
	}

	protected void expectNotFound(ResultActions response) throws Exception {
		response.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	/** Sends the CSRF token the way the FE does: reads it from the cookie and repeats it in the header. */
	protected ResultActions postJson(Cookie signIn, String path, String json) throws Exception {
		return sendJson(post(path), signIn, json);
	}

	protected ResultActions sendJson(MockHttpServletRequestBuilder request, Cookie signIn, String json)
			throws Exception {
		var csrf = mockMvc.perform(get("/api/auth/methods")).andReturn().getResponse().getCookie("XSRF-TOKEN");
		return mockMvc.perform(request
				.cookie(signIn, csrf)
				.header("X-XSRF-TOKEN", csrf.getValue())
				.contentType(MediaType.APPLICATION_JSON)
				.content(json));
	}

	/** Goes through the whole redirect flow as a browser would and returns the sign-in cookie. */
	protected Cookie signIn(String subject, String email) throws Exception {
		var start = mockMvc.perform(get("/api/auth/google"))
				.andExpect(status().isFound())
				.andReturn()
				.getResponse();
		assertThat(start.getRedirectedUrl()).startsWith(GOOGLE.url("/authorize"));
		var query = UriComponentsBuilder.fromUriString(start.getRedirectedUrl()).build().getQueryParams();
		var state = UriUtils.decode(query.getFirst("state"), "UTF-8");
		var code = GOOGLE.authorize(subject, email, true, query.getFirst("nonce"));

		return mockMvc.perform(get("/api/auth/google/callback")
						.queryParam("code", code)
						.queryParam("state", state)
						.cookie(start.getCookies()))
				.andExpect(redirectedUrl("/"))
				.andReturn()
				.getResponse()
				.getCookie(AUTH_COOKIE);
	}

}
