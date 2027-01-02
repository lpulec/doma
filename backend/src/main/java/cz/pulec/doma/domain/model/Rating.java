package cz.pulec.doma.domain.model;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/** The rating of a recipe as a particular member sees it. The average is exact, only the response rounds it. */
public record Rating(int count, Optional<BigDecimal> average, Optional<Integer> own) {

	public Rating {
		Objects.requireNonNull(average, "average");
		Objects.requireNonNull(own, "own");
	}

	public static Rating unrated() {
		return new Rating(0, Optional.empty(), Optional.empty());
	}

}
