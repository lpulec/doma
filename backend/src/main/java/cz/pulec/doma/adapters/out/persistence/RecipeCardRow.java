package cz.pulec.doma.adapters.out.persistence;

import java.math.BigDecimal;
import java.util.UUID;

/** A card as the database returns it, without the labels. */
interface RecipeCardRow {

	UUID getId();

	String getName();

	String getDifficulty();

	int getPortions();

	int getRatingCount();

	BigDecimal getAverage();

}
