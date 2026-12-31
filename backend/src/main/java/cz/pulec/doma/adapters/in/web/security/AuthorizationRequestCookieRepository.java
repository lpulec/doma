package cz.pulec.doma.adapters.in.web.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.web.util.WebUtils;
import tools.jackson.databind.json.JsonMapper;

/**
 * Keeps the Google sign-in in progress in an encrypted cookie instead of a server session, so that any instance of the
 * application can finish it. The interface requires null when there is no sign-in in progress.
 */
class AuthorizationRequestCookieRepository implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

	static final String COOKIE_NAME = "DOMA_GOOGLE_SIGN_IN";

	private static final Duration VALIDITY = Duration.ofMinutes(5);

	private final JsonMapper jsonMapper = new JsonMapper();
	private final CookieCipher cipher;
	private final boolean secureCookie;

	AuthorizationRequestCookieRepository(byte[] secret, boolean secureCookie) {
		this.cipher = new CookieCipher(secret, "google-sign-in-cookie");
		this.secureCookie = secureCookie;
	}

	@Override
	public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
		return Optional.ofNullable(WebUtils.getCookie(request, COOKIE_NAME))
				.flatMap(cookie -> cipher.decrypt(cookie.getValue()))
				.map(json -> jsonMapper.readValue(json, SignInInProgress.class).toAuthorizationRequest())
				.orElse(null);
	}

	@Override
	public void saveAuthorizationRequest(OAuth2AuthorizationRequest authorizationRequest, HttpServletRequest request,
			HttpServletResponse response) {
		var json = jsonMapper.writeValueAsBytes(SignInInProgress.of(authorizationRequest));
		response.addCookie(cookie(cipher.encrypt(json), VALIDITY));
	}

	@Override
	public OAuth2AuthorizationRequest removeAuthorizationRequest(HttpServletRequest request,
			HttpServletResponse response) {
		var authorizationRequest = loadAuthorizationRequest(request);
		response.addCookie(cookie("", Duration.ZERO));
		return authorizationRequest;
	}

	private Cookie cookie(String value, Duration maxAge) {
		return SignInCookies.create(COOKIE_NAME, value, GoogleClientConfiguration.SIGN_IN_PATH, maxAge, secureCookie);
	}

	/** Only what finishing the sign-in needs, a browser limits a cookie to 4 kB. */
	private record SignInInProgress(String authorizationUri, String clientId, String redirectUri, Set<String> scopes,
			String state, Map<String, Object> attributes) {

		static SignInInProgress of(OAuth2AuthorizationRequest request) {
			return new SignInInProgress(request.getAuthorizationUri(), request.getClientId(), request.getRedirectUri(),
					request.getScopes(), request.getState(), request.getAttributes());
		}

		OAuth2AuthorizationRequest toAuthorizationRequest() {
			return OAuth2AuthorizationRequest.authorizationCode()
					.authorizationUri(authorizationUri)
					.clientId(clientId)
					.redirectUri(redirectUri)
					.scopes(scopes)
					.state(state)
					.attributes(attributes)
					.build();
		}

	}

}
