package cz.pulec.doma.domain.model;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record ShoppingListItem(UUID id, String name, Optional<BigDecimal> amount, Optional<String> unit,
		boolean checked) {

	public ShoppingListItem {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(name, "name");
		Objects.requireNonNull(amount, "amount");
		Objects.requireNonNull(unit, "unit");
	}

	/** Whether the item reads the same, however many decimal places the amounts are written with. */
	boolean hasSameContentAs(ShoppingListItem other) {
		var sameAmount = amount.isPresent() && other.amount.isPresent()
				? amount.get().compareTo(other.amount.get()) == 0
				: amount.equals(other.amount);
		return id.equals(other.id) && name.equals(other.name) && unit.equals(other.unit) && sameAmount;
	}

}
