package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.GoogleIdentity;
import cz.pulec.doma.domain.model.UserAccount;

public interface SignInWithGoogleUseCase {

	/** Returns the account of the person, a new one at the first sign-in. */
	UserAccount signIn(GoogleIdentity identity);

}
