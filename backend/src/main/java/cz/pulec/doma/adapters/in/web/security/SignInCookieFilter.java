package cz.pulec.doma.adapters.in.web.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import java.util.Optional;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

/** Signs the user in for the current request when it carries a valid sign-in cookie. */
class SignInCookieFilter extends OncePerRequestFilter {

	private final AuthTokens authTokens;

	SignInCookieFilter(AuthTokens authTokens) {
		this.authTokens = Objects.requireNonNull(authTokens, "authTokens");
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		Optional.ofNullable(WebUtils.getCookie(request, SignInCookies.AUTH_COOKIE))
				.flatMap(cookie -> authTokens.readUserId(cookie.getValue()))
				.ifPresent(SignedInUser::set);
		chain.doFilter(request, response);
	}

}
