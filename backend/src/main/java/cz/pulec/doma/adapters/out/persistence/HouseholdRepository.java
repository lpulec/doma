package cz.pulec.doma.adapters.out.persistence;

import cz.pulec.doma.domain.model.Invitation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface HouseholdRepository extends JpaRepository<HouseholdEntity, UUID> {

	// The join must not fetch, the household would then contain only the member with this ID.
	@Query("""
			select household
			from HouseholdEntity household
			join household.members member
			where member.id = :memberId
			""")
	Optional<HouseholdEntity> findByMemberId(UUID memberId);

	@Query("""
			select new cz.pulec.doma.adapters.out.persistence.MembershipRow(household.id, household.name, member)
			from HouseholdEntity household
			join household.members member
			where member.userId = :userId
			""")
	Optional<MembershipRow> findMembership(UUID userId);

	@Query("""
			select new cz.pulec.doma.domain.model.Invitation(member.id, household.id, household.name)
			from HouseholdEntity household
			join household.members member
			where member.email = :email and member.access = INVITED
			""")
	List<Invitation> findPendingInvitations(String email);

}
