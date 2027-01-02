package cz.pulec.doma.adapters.out.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "meal_plan")
@Getter
@Setter
public class MealPlanEntity {

	@Id
	private UUID id;

	private UUID householdId;

	private UUID authorId;

	private String authorName;

	private String name;

	private Instant createdAt;

	/** Empty until the plan is saved for the first time. */
	@Version
	private Long version;

	// Not an @OrderColumn, which would read the gap left by a deleted recipe as a missing element.
	@ElementCollection
	@CollectionTable(name = "meal_plan_recipe", joinColumns = @JoinColumn(name = "meal_plan_id"))
	@OrderBy("position")
	private List<MealPlanRecipeEmbeddable> recipes = new ArrayList<>();

}
