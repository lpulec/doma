package cz.pulec.doma.adapters.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface ShoppingListRepository extends JpaRepository<ShoppingListEntity, UUID> {

	@EntityGraph(attributePaths = "items")
	Optional<ShoppingListEntity> findByIdAndHouseholdId(UUID id, UUID householdId);

	@Query("""
			select new cz.pulec.doma.adapters.out.persistence.ShoppingListSummaryRow(list.id, list.name,
					list.authorName, list.createdAt, list.updatedByName)
			from ShoppingListEntity list
			where list.householdId = :householdId
			order by list.createdAt desc, list.id
			""")
	List<ShoppingListSummaryRow> findSummaries(UUID householdId);

	// A direct update, which leaves the version of the list alone. The loaded entities are dropped as they are stale.
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("""
			update ShoppingListItemEntity item set item.checked = :checked
			where item.id = :itemId and exists (
					select list.id from ShoppingListEntity list join list.items listed
					where list.id = :shoppingListId and list.householdId = :householdId and listed.id = item.id)
			""")
	int setChecked(UUID householdId, UUID shoppingListId, UUID itemId, boolean checked);

	// Bulk updates leave the version alone, so that a rename does not collide with an edit of the list.
	@Modifying
	@Query("""
			update ShoppingListEntity list set list.authorName = :name
			where list.householdId = :householdId and list.authorId = :userId
			""")
	void renameAuthor(UUID householdId, UUID userId, String name);

	@Modifying
	@Query("""
			update ShoppingListEntity list set list.updatedByName = :name
			where list.householdId = :householdId and list.updatedById = :userId
			""")
	void renameLastEditor(UUID householdId, UUID userId, String name);

}
