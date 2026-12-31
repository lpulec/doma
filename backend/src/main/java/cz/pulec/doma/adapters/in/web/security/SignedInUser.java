package cz.pulec.doma.adapters.in.web.security;

import java.util.List;
import java.util.UUID;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/** The user of the current request, as identified by the sign-in cookie. */
public final class SignedInUser {

	private SignedInUser() {
	}

	/** Only for endpoints that require sign-in. */
	public static UUID id() {
		return (UUID) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
	}

	static void set(UUID userId) {
		var context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(userId, null, List.of()));
		SecurityContextHolder.setContext(context);
	}

}
