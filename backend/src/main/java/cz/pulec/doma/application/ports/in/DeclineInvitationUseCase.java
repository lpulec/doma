package cz.pulec.doma.application.ports.in;

import java.util.UUID;

public interface DeclineInvitationUseCase {

	/** Throws InvitationNotFoundException also when the invitation belongs to someone else or is not pending. */
	void declineInvitation(UUID userId, UUID invitationId);

}
