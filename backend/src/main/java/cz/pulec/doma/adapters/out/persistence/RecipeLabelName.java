package cz.pulec.doma.adapters.out.persistence;

import java.util.UUID;

/** One label of one recipe. */
record RecipeLabelName(UUID recipeId, String name) {
}
