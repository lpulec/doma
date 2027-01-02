package cz.pulec.doma.adapters.in.web.mapper;

import cz.pulec.doma.adapters.in.web.api.model.RatingSummary;
import cz.pulec.doma.adapters.in.web.api.model.Recipe;
import cz.pulec.doma.adapters.in.web.api.model.RecipePage;
import cz.pulec.doma.adapters.in.web.api.model.RecipeRating;
import cz.pulec.doma.adapters.in.web.api.model.RecipeRequest;
import cz.pulec.doma.adapters.in.web.api.model.RecipeSort;
import cz.pulec.doma.adapters.in.web.api.model.SortDirection;
import cz.pulec.doma.domain.model.Rating;
import cz.pulec.doma.domain.model.RecipeDetails;
import cz.pulec.doma.domain.model.RecipeOrder;
import cz.pulec.doma.domain.model.RecipeView;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface RecipeWebMapper {

	@Mapping(target = ".", source = "recipe")
	@Mapping(target = ".", source = "recipe.details")
	Recipe toResponse(RecipeView view);

	RecipePage toResponse(cz.pulec.doma.domain.model.RecipePage page);

	cz.pulec.doma.adapters.in.web.api.model.RecipeSummary toResponse(
			cz.pulec.doma.domain.model.RecipeSummary summary);

	RecipeDetails toDomain(RecipeRequest request);

	// An unrated recipe has no average, which is not the same as 0.
	default RecipeRating toResponse(Rating rating) {
		var response = new RecipeRating(rating.count());
		rating.average().map(RecipeWebMapper::rounded).ifPresent(response::setAverage);
		rating.own().ifPresent(response::setOwn);
		return response;
	}

	default RecipeOrder toOrder(RecipeSort sort, SortDirection direction) {
		return new RecipeOrder(RecipeOrder.Key.valueOf(sort.name()), direction == SortDirection.ASC);
	}

	default RatingSummary toRatingSummary(Rating rating) {
		var response = new RatingSummary(rating.count());
		rating.average().map(RecipeWebMapper::rounded).ifPresent(response::setAverage);
		return response;
	}

	private static BigDecimal rounded(BigDecimal average) {
		return average.setScale(1, RoundingMode.HALF_UP);
	}

	default OffsetDateTime toOffsetDateTime(Instant instant) {
		return instant.atOffset(ZoneOffset.UTC);
	}

}
