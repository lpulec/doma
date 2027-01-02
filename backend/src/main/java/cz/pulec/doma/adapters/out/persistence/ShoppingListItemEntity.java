package cz.pulec.doma.adapters.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "shopping_list_item")
@Getter
@Setter
public class ShoppingListItemEntity {

	@Id
	private UUID id;

	private int position;

	private String name;

	private BigDecimal amount;

	private String unit;

	/** Saving the list never writes it, so that a check made at the same moment is not lost. */
	@Column(updatable = false)
	private boolean checked;

}
