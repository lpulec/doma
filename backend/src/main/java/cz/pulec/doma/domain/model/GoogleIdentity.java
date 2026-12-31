package cz.pulec.doma.domain.model;

import java.util.Locale;
import java.util.Objects;

/** What Google states about the person signing in. */
public record GoogleIdentity(String subject, String email, boolean emailVerified) {

	public GoogleIdentity {
		Objects.requireNonNull(subject, "subject");
		// Letter case does not distinguish e-mails, the whole application works with lower case.
		email = Objects.requireNonNull(email, "email").toLowerCase(Locale.ROOT);
	}

	/** Only a verified e-mail proves that the person owns it. */
	public void requireVerifiedEmail() {
		if (!emailVerified) {
			throw new SignInRejectedException("Google has not verified the e-mail.");
		}
	}

}
