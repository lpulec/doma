package cz.pulec.doma.domain.model;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;

public record Ingredient(String name, Optional<BigDecimal> amount, Optional<String> unit) {

	private static final int AMOUNT_DECIMAL_PLACES = 2;

	public Ingredient {
		Objects.requireNonNull(name, "name");
		Objects.requireNonNull(amount, "amount");
		Objects.requireNonNull(unit, "unit");
	}

	/**
	 * The property which breaks the rules, if any. An amount has at most two decimal places. A unit needs an amount and
	 * has to be one of the allowed ones.
	 */
	public Optional<String> invalidProperty(Collection<String> allowedUnits) {
		// The database would silently round the other places away. Trailing zeros do not count.
		if (amount.map(value -> value.stripTrailingZeros().scale() > AMOUNT_DECIMAL_PLACES).orElse(false)) {
			return Optional.of("amount");
		}
		var unitAllowed = unit.map(value -> amount.isPresent() && allowedUnits.contains(value)).orElse(true);
		return unitAllowed ? Optional.empty() : Optional.of("unit");
	}

}
