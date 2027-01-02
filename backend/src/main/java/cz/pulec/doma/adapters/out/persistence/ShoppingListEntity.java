package cz.pulec.doma.adapters.out.persistence;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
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
@Table(name = "shopping_list")
@Getter
@Setter
public class ShoppingListEntity {

	@Id
	private UUID id;

	private UUID householdId;

	private UUID authorId;

	private String authorName;

	private String name;

	private Instant createdAt;

	/** Empty until somebody changes the list, as is the name. */
	private UUID updatedById;

	private String updatedByName;

	/** Empty until the list is saved for the first time. */
	@Version
	private Long version;

	@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
	@JoinColumn(name = "shopping_list_id", nullable = false)
	@OrderBy("position")
	private List<ShoppingListItemEntity> items = new ArrayList<>();

}
