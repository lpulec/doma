package cz.pulec.doma.adapters.in.web.security;

import jakarta.servlet.http.Cookie;
import java.time.Duration;

/** Attributes shared by all cookies of the sign-in. */
final class SignInCookies {

	/** Holds the token of the signed-in user. */
	static final String AUTH_COOKIE = "DOMA_AUTH";

	private SignInCookies() {
	}

	static Cookie create(String name, String value, String path, Duration maxAge, boolean secure) {
		var cookie = new Cookie(name, value);
		cookie.setHttpOnly(true);
		cookie.setSecure(secure);
		cookie.setPath(path);
		cookie.setMaxAge(Math.toIntExact(maxAge.toSeconds()));
		// Lax still sends the cookie when Google redirects the browser back.
		cookie.setAttribute("SameSite", "Lax");
		return cookie;
	}

}
