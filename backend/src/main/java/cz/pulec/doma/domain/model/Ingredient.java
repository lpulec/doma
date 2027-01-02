package cz.pulec.doma.domain.model;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

public record Ingredient(String name, Optional<BigDecimal> amount, Optional<String> unit) {

	public Ingredient {
		Objects.requireNonNull(name, "name");
		Objects.requireNonNull(amount, "amount");
		Objects.requireNonNull(unit, "unit");
	}

}
