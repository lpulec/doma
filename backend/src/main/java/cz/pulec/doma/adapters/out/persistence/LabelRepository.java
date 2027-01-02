package cz.pulec.doma.adapters.out.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface LabelRepository extends JpaRepository<LabelEntity, UUID> {

	// Two members may add the same label at the same moment, both must succeed.
	@Modifying
	@Query(nativeQuery = true, value = """
			insert into label (id, household_id, name, name_key)
			values (:id, :householdId, :name, :nameKey)
			on conflict (household_id, name_key) do nothing
			""")
	void insertIfMissing(UUID id, UUID householdId, String name, String nameKey);

	List<LabelEntity> findByHouseholdIdAndNameKeyIn(UUID householdId, List<String> nameKeys);

	List<LabelEntity> findByHouseholdIdOrderByName(UUID householdId);

}
