package cz.pulec.doma.adapters.in.web;

import cz.pulec.doma.adapters.in.web.api.HouseholdApi;
import cz.pulec.doma.adapters.in.web.api.model.CreateHouseholdRequest;
import cz.pulec.doma.adapters.in.web.api.model.Household;
import cz.pulec.doma.adapters.in.web.api.model.Member;
import cz.pulec.doma.adapters.in.web.api.model.MemberRequest;
import cz.pulec.doma.adapters.in.web.mapper.HouseholdWebMapper;
import cz.pulec.doma.adapters.in.web.security.SignedInUser;
import cz.pulec.doma.application.ports.in.AddMemberUseCase;
import cz.pulec.doma.application.ports.in.CreateHouseholdUseCase;
import cz.pulec.doma.application.ports.in.GetHouseholdUseCase;
import cz.pulec.doma.application.ports.in.RemoveMemberUseCase;
import cz.pulec.doma.application.ports.in.UpdateMemberUseCase;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class HouseholdController implements HouseholdApi {

	private final CreateHouseholdUseCase createHousehold;
	private final GetHouseholdUseCase getHousehold;
	private final AddMemberUseCase addMember;
	private final UpdateMemberUseCase updateMember;
	private final RemoveMemberUseCase removeMember;
	private final HouseholdWebMapper mapper;

	HouseholdController(CreateHouseholdUseCase createHousehold, GetHouseholdUseCase getHousehold,
			AddMemberUseCase addMember, UpdateMemberUseCase updateMember, RemoveMemberUseCase removeMember,
			HouseholdWebMapper mapper) {
		this.createHousehold = Objects.requireNonNull(createHousehold, "createHousehold");
		this.getHousehold = Objects.requireNonNull(getHousehold, "getHousehold");
		this.addMember = Objects.requireNonNull(addMember, "addMember");
		this.updateMember = Objects.requireNonNull(updateMember, "updateMember");
		this.removeMember = Objects.requireNonNull(removeMember, "removeMember");
		this.mapper = Objects.requireNonNull(mapper, "mapper");
	}

	@Override
	public ResponseEntity<Household> createHousehold(CreateHouseholdRequest request) {
		var household = createHousehold.createHousehold(SignedInUser.id(), request.getName(),
				request.getFounderName());
		return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(household));
	}

	@Override
	public ResponseEntity<Household> getHousehold(UUID householdId) {
		var household = getHousehold.getHousehold(SignedInUser.id(), householdId);
		return ResponseEntity.ok(mapper.toResponse(household));
	}

	@Override
	public ResponseEntity<Member> addMember(UUID householdId, MemberRequest request) {
		var member = addMember.addMember(SignedInUser.id(), householdId, mapper.toDomain(request));
		return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(member));
	}

	@Override
	public ResponseEntity<Member> updateMember(UUID householdId, UUID memberId, MemberRequest request) {
		var member = updateMember.updateMember(SignedInUser.id(), householdId, memberId, mapper.toDomain(request));
		return ResponseEntity.ok(mapper.toResponse(member));
	}

	@Override
	public ResponseEntity<Void> removeMember(UUID householdId, UUID memberId) {
		removeMember.removeMember(SignedInUser.id(), householdId, memberId);
		return ResponseEntity.noContent().build();
	}

}
