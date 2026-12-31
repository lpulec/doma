package cz.pulec.doma.application.ports.out;

import cz.pulec.doma.domain.model.UserAccount;
import java.util.Optional;
import java.util.UUID;

public interface UserAccountPort {

	Optional<UserAccount> findById(UUID id);

	Optional<UserAccount> findByEmail(String email);

	Optional<UserAccount> findByGoogleSubject(String googleSubject);

	/** Throws SignInRejectedException when another account already has the e-mail or the Google subject. */
	void save(UserAccount account);

}
