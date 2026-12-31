package cz.pulec.doma.adapters.in.web.security;

import cz.pulec.doma.adapters.in.web.api.model.AuthMethod;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/** The ways to sign in that work in this environment. */
@Component
public class SignInMethods {

	private final ObjectProvider<GoogleSignIn> googleSignIn;

	SignInMethods(ObjectProvider<GoogleSignIn> googleSignIn) {
		this.googleSignIn = Objects.requireNonNull(googleSignIn, "googleSignIn");
	}

	public List<AuthMethod> available() {
		// The Google sign-in exists only when it is configured, otherwise the list is empty.
		return googleSignIn.stream().map(google -> AuthMethod.GOOGLE).toList();
	}

}
