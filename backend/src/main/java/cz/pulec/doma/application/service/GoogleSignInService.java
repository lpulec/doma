package cz.pulec.doma.application.service;

import cz.pulec.doma.application.ports.in.SignInWithGoogleUseCase;
import cz.pulec.doma.application.ports.out.UserAccountPort;
import cz.pulec.doma.domain.model.GoogleIdentity;
import cz.pulec.doma.domain.model.SignInRejectedException;
import cz.pulec.doma.domain.model.UserAccount;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class GoogleSignInService implements SignInWithGoogleUseCase {

	private final UserAccountPort userAccountPort;

	public GoogleSignInService(UserAccountPort userAccountPort) {
		this.userAccountPort = Objects.requireNonNull(userAccountPort, "userAccountPort");
	}

	@Override
	public UserAccount signIn(GoogleIdentity identity) {
		Objects.requireNonNull(identity, "identity");
		identity.requireVerifiedEmail();
		// An e-mail held by an account of another Google subject must not open that account.
		userAccountPort.findByEmail(identity.email())
				.filter(account -> !identity.subject().equals(account.googleSubject()))
				.ifPresent(account -> {
					throw new SignInRejectedException("The e-mail belongs to a different Google account.");
				});
		return userAccountPort.findByGoogleSubject(identity.subject())
				.orElseGet(() -> createAccount(identity));
	}

	private UserAccount createAccount(GoogleIdentity identity) {
		var account = new UserAccount(UUID.randomUUID(), identity.email(), identity.subject());
		userAccountPort.save(account);
		return account;
	}

}
