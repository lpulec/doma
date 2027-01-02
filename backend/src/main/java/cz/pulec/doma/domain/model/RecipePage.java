package cz.pulec.doma.domain.model;

import java.util.List;

public record RecipePage(List<RecipeSummary> items, int page, int size, long totalItems) {
}
