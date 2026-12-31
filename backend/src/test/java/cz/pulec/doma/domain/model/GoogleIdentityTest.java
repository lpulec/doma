package cz.pulec.doma.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GoogleIdentityTest {

	@Test
	@DisplayName("The one where Google does not mark the e-mail as verified and the sign-in is rejected.")
	void unverifiedEmailIsRejected() {
		var identity = new GoogleIdentity("google-jana", "jana@example.com", false);

		assertThatThrownBy(identity::requireVerifiedEmail).isInstanceOf(SignInRejectedException.class);
	}

	@Test
	@DisplayName("The one where Google sends the e-mail with capital letters and it counts as the same e-mail.")
	void emailIsInLowerCase() {
		var identity = new GoogleIdentity("google-jana", "Jana@Example.com", true);

		assertThat(identity.email()).isEqualTo("jana@example.com");
	}

}
