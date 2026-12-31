package cz.pulec.doma.application.service;

import cz.pulec.doma.application.ports.in.AddMemberUseCase;
import cz.pulec.doma.application.ports.in.CreateHouseholdUseCase;
import cz.pulec.doma.application.ports.in.GetHouseholdUseCase;
import cz.pulec.doma.application.ports.in.RemoveMemberUseCase;
import cz.pulec.doma.application.ports.in.UpdateMemberUseCase;
import cz.pulec.doma.application.ports.out.HouseholdPort;
import cz.pulec.doma.application.ports.out.UserAccountPort;
import cz.pulec.doma.domain.model.AccountNotFoundException;
import cz.pulec.doma.domain.model.AlreadyInHouseholdException;
import cz.pulec.doma.domain.model.Household;
import cz.pulec.doma.domain.model.HouseholdNotFoundException;
import cz.pulec.doma.domain.model.Member;
import cz.pulec.doma.domain.model.MemberDetails;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class HouseholdService
		implements CreateHouseholdUseCase, GetHouseholdUseCase, AddMemberUseCase, UpdateMemberUseCase,
		RemoveMemberUseCase {

	private final HouseholdPort householdPort;
	private final UserAccountPort userAccountPort;

	public HouseholdService(HouseholdPort householdPort, UserAccountPort userAccountPort) {
		this.householdPort = Objects.requireNonNull(householdPort, "householdPort");
		this.userAccountPort = Objects.requireNonNull(userAccountPort, "userAccountPort");
	}

	@Override
	public Household createHousehold(UUID userId, String name, String founderName) {
		var founder = userAccountPort.findById(Objects.requireNonNull(userId, "userId"))
				.orElseThrow(AccountNotFoundException::new);
		if (householdPort.findMembership(userId).isPresent()) {
			throw new AlreadyInHouseholdException();
		}
		var household = Household.found(name, founder, founderName);
		householdPort.save(household);
		return household;
	}

	@Override
	@Transactional(readOnly = true)
	public Household getHousehold(UUID userId, UUID householdId) {
		return accessibleHousehold(userId, householdId);
	}

	@Override
	public Member addMember(UUID userId, UUID householdId, MemberDetails details) {
		var household = administeredHousehold(userId, householdId);
		var member = Member.added(details.name(), details.type(), details.role(), details.email());
		householdPort.save(household.add(member));
		return member;
	}

	@Override
	public Member updateMember(UUID userId, UUID householdId, UUID memberId, MemberDetails details) {
		var household = administeredHousehold(userId, householdId).update(memberId, details);
		householdPort.save(household);
		return household.member(memberId);
	}

	@Override
	public void removeMember(UUID userId, UUID householdId, UUID memberId) {
		householdPort.save(administeredHousehold(userId, householdId).remove(memberId));
	}

	private Household administeredHousehold(UUID userId, UUID householdId) {
		var household = accessibleHousehold(userId, householdId);
		household.requireAdministrator(userId);
		return household;
	}

	private Household accessibleHousehold(UUID userId, UUID householdId) {
		Objects.requireNonNull(userId, "userId");
		return householdPort.findById(Objects.requireNonNull(householdId, "householdId"))
				.filter(found -> found.isAccessibleTo(userId))
				.orElseThrow(HouseholdNotFoundException::new);
	}

}
