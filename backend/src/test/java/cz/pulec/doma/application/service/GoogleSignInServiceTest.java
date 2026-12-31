package cz.pulec.doma.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import cz.pulec.doma.application.ports.out.UserAccountPort;
import cz.pulec.doma.domain.model.GoogleIdentity;
import cz.pulec.doma.domain.model.SignInRejectedException;
import cz.pulec.doma.domain.model.UserAccount;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GoogleSignInServiceTest {

	private final UserAccountPort userAccountPort = mock(UserAccountPort.class);
	private final GoogleSignInService service = new GoogleSignInService(userAccountPort);

	@Test
	@DisplayName("The one where Jana signs in with Google for the first time with a verified e-mail and gets an "
			+ "account.")
	void firstSignInCreatesAccount() {
		given(userAccountPort.findByEmail("jana@example.com")).willReturn(Optional.empty());

		var account = service.signIn(new GoogleIdentity("google-jana", "jana@example.com", true));

		assertThat(account.email()).isEqualTo("jana@example.com");
		assertThat(account.googleSubject()).isEqualTo("google-jana");
		assertThat(account.id()).isNotNull();
		verify(userAccountPort).save(account);
	}

	@Test
	@DisplayName("The one where Jana signs in again with the same Google account and gets her existing account.")
	void returningUserGetsExistingAccount() {
		var existing = new UserAccount(UUID.randomUUID(), "jana@example.com", "google-jana");
		given(userAccountPort.findByEmail("jana@example.com")).willReturn(Optional.of(existing));
		given(userAccountPort.findByGoogleSubject("google-jana")).willReturn(Optional.of(existing));

		var account = service.signIn(new GoogleIdentity("google-jana", "jana@example.com", true));

		assertThat(account).isEqualTo(existing);
		verify(userAccountPort, never()).save(any());
	}

	@Test
	@DisplayName("The one where the e-mail already belongs to a different Google account and the sign-in is rejected.")
	void emailOfDifferentGoogleAccountIsRejected() {
		given(userAccountPort.findByEmail("jana@example.com"))
				.willReturn(Optional.of(new UserAccount(UUID.randomUUID(), "jana@example.com", "google-first")));
		var identity = new GoogleIdentity("google-second", "jana@example.com", true);

		assertThatThrownBy(() -> service.signIn(identity)).isInstanceOf(SignInRejectedException.class);
	}

	@Test
	@DisplayName("The one where Google does not mark the e-mail as verified and the sign-in is rejected.")
	void unverifiedEmailIsRejected() {
		given(userAccountPort.findByEmail("jana@example.com")).willReturn(Optional.empty());
		var identity = new GoogleIdentity("google-jana", "jana@example.com", false);

		assertThatThrownBy(() -> service.signIn(identity)).isInstanceOf(SignInRejectedException.class);
	}

}
