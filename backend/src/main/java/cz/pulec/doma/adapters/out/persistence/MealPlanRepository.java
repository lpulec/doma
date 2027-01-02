package cz.pulec.doma.adapters.out.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface MealPlanRepository extends JpaRepository<MealPlanEntity, UUID> {

	// Reads the recipes in the same query, not one query per plan.
	@EntityGraph(attributePaths = "recipes")
	List<MealPlanEntity> findByHouseholdIdOrderByCreatedAtDescId(UUID householdId);

	@EntityGraph(attributePaths = "recipes")
	List<MealPlanEntity> findByHouseholdIdAndIdIn(UUID householdId, Collection<UUID> ids);

	@EntityGraph(attributePaths = "recipes")
	Optional<MealPlanEntity> findByIdAndHouseholdId(UUID id, UUID householdId);

	// A bulk update leaves the version alone, so that a rename does not collide with an edit of the plan.
	@Modifying
	@Query("""
			update MealPlanEntity plan set plan.authorName = :authorName
			where plan.householdId = :householdId and plan.authorId = :authorId
			""")
	void renameAuthor(UUID householdId, UUID authorId, String authorName);

}
