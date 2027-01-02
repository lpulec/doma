package cz.pulec.doma.application.service;

import cz.pulec.doma.application.ports.in.AcceptInvitationUseCase;
import cz.pulec.doma.application.ports.in.DeclineInvitationUseCase;
import cz.pulec.doma.application.ports.out.HouseholdPort;
import cz.pulec.doma.application.ports.out.MealPlanPort;
import cz.pulec.doma.application.ports.out.ShoppingListPort;
import cz.pulec.doma.application.ports.out.RecipePort;
import cz.pulec.doma.application.ports.out.UserAccountPort;
import cz.pulec.doma.domain.model.AccountNotFoundException;
import cz.pulec.doma.domain.model.AlreadyInHouseholdException;
import cz.pulec.doma.domain.model.Household;
import cz.pulec.doma.domain.model.Membership;
import cz.pulec.doma.domain.model.NotFoundException;
import cz.pulec.doma.domain.model.UserAccount;
import java.util.Objects;
import java.util.UUID;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class InvitationService implements AcceptInvitationUseCase, DeclineInvitationUseCase {

	@NonNull
	private final HouseholdPort householdPort;
	@NonNull
	private final UserAccountPort userAccountPort;
	@NonNull
	private final RecipePort recipePort;
	@NonNull
	private final MealPlanPort mealPlanPort;
	@NonNull
	private final ShoppingListPort shoppingListPort;

	@Override
	public Membership acceptInvitation(UUID userId, UUID invitationId) {
		if (householdPort.findMembership(Objects.requireNonNull(userId, "userId")).isPresent()) {
			throw new AlreadyInHouseholdException();
		}
		var household = householdOf(invitationId).acceptInvitation(invitationId, accountOf(userId));
		householdPort.save(household);
		var membership = household.membershipOf(userId);
		// The member may have been renamed while without access.
		var memberName = membership.member().name();
		recipePort.renameAuthor(membership.householdId(), userId, memberName);
		mealPlanPort.renameAuthor(membership.householdId(), userId, memberName);
		shoppingListPort.renameMember(membership.householdId(), userId, memberName);
		return membership;
	}

	@Override
	public void declineInvitation(UUID userId, UUID invitationId) {
		householdPort.save(householdOf(invitationId).declineInvitation(invitationId, accountOf(userId)));
	}

	private Household householdOf(UUID invitationId) {
		return householdPort.findByInvitation(Objects.requireNonNull(invitationId, "invitationId"))
				.orElseThrow(NotFoundException::new);
	}

	private UserAccount accountOf(UUID userId) {
		return userAccountPort.findById(Objects.requireNonNull(userId, "userId"))
				.orElseThrow(AccountNotFoundException::new);
	}

}
