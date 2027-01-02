package cz.pulec.doma.adapters.out.persistence;

import cz.pulec.doma.domain.model.Difficulty;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.JoinTable;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "recipe")
@Getter
@Setter
public class RecipeEntity {

	@Id
	private UUID id;

	private UUID householdId;

	private UUID authorId;

	/** Editing a recipe never changes it. */
	@Column(updatable = false)
	private String authorName;

	private String name;

	private int portions;

	@Enumerated(EnumType.STRING)
	private Difficulty difficulty;

	private String instructions;

	private String notes;

	private Instant createdAt;

	/** Empty until the recipe is saved for the first time. */
	@Version
	private Long version;

	@ManyToMany
	@JoinTable(name = "recipe_label", joinColumns = @JoinColumn(name = "recipe_id"),
			inverseJoinColumns = @JoinColumn(name = "label_id"))
	@OrderBy("name")
	private Set<LabelEntity> labels = new LinkedHashSet<>();

	@ElementCollection
	@CollectionTable(name = "recipe_ingredient", joinColumns = @JoinColumn(name = "recipe_id"))
	@OrderColumn(name = "position")
	private List<IngredientEmbeddable> ingredients = new ArrayList<>();

}
