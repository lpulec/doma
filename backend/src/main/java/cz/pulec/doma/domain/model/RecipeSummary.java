package cz.pulec.doma.domain.model;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** What a card in the list of recipes shows. */
public record RecipeSummary(UUID id, String name, Difficulty difficulty, int portions, List<String> labels,
		Rating rating) {

	public RecipeSummary {
		labels = List.copyOf(labels);
		Objects.requireNonNull(rating, "rating");
	}

	/** A recipe without labels and ratings. */
	public RecipeSummary(UUID id, String name, Difficulty difficulty, int portions) {
		this(id, name, difficulty, portions, List.of(), Rating.unrated());
	}

	public RecipeSummary withLabels(List<String> newLabels) {
		return new RecipeSummary(id, name, difficulty, portions, newLabels, rating);
	}

}
