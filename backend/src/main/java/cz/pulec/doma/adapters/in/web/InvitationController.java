package cz.pulec.doma.adapters.in.web;

import cz.pulec.doma.adapters.in.web.api.InvitationApi;
import cz.pulec.doma.adapters.in.web.api.model.Membership;
import cz.pulec.doma.adapters.in.web.mapper.CurrentUserMapper;
import cz.pulec.doma.adapters.in.web.security.SignedInUser;
import cz.pulec.doma.application.ports.in.AcceptInvitationUseCase;
import cz.pulec.doma.application.ports.in.DeclineInvitationUseCase;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class InvitationController implements InvitationApi {

	private final AcceptInvitationUseCase acceptInvitation;
	private final DeclineInvitationUseCase declineInvitation;
	private final CurrentUserMapper mapper;

	InvitationController(AcceptInvitationUseCase acceptInvitation, DeclineInvitationUseCase declineInvitation,
			CurrentUserMapper mapper) {
		this.acceptInvitation = Objects.requireNonNull(acceptInvitation, "acceptInvitation");
		this.declineInvitation = Objects.requireNonNull(declineInvitation, "declineInvitation");
		this.mapper = Objects.requireNonNull(mapper, "mapper");
	}

	@Override
	public ResponseEntity<Membership> acceptInvitation(UUID invitationId) {
		var membership = acceptInvitation.acceptInvitation(SignedInUser.id(), invitationId);
		return ResponseEntity.ok(mapper.toMembership(membership));
	}

	@Override
	public ResponseEntity<Void> declineInvitation(UUID invitationId) {
		declineInvitation.declineInvitation(SignedInUser.id(), invitationId);
		return ResponseEntity.noContent().build();
	}

}
