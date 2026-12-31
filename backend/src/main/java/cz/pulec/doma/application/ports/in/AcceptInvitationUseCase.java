package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.Membership;
import java.util.UUID;

public interface AcceptInvitationUseCase {

	Membership acceptInvitation(UUID userId, UUID invitationId);

}
