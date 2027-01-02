package cz.pulec.doma.adapters.out.persistence.mapper;

import cz.pulec.doma.adapters.out.persistence.MealPlanEntity;
import cz.pulec.doma.adapters.out.persistence.MealPlanRecipeEmbeddable;
import cz.pulec.doma.domain.model.MealPlan;
import cz.pulec.doma.domain.model.MealPlanRecipe;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface MealPlanMapper {

	/** Only the IDs of the recipes are stored, their current names are given. */
	MealPlan toDomain(MealPlanEntity entity, @Context Map<UUID, String> recipeNames);

	@Mapping(target = "version", ignore = true)
	MealPlanEntity toEntity(MealPlan mealPlan);

	@Mapping(target = "version", ignore = true)
	void updateEntity(MealPlan mealPlan, @MappingTarget MealPlanEntity entity);

	default List<MealPlanRecipe> toRecipes(List<MealPlanRecipeEmbeddable> rows,
			@Context Map<UUID, String> recipeNames) {
		// Adds to every stored ID the name of its recipe, the rows are already in order.
		return rows.stream()
				.map(row -> new MealPlanRecipe(row.getRecipeId(), recipeNames.get(row.getRecipeId())))
				.toList();
	}

	default List<MealPlanRecipeEmbeddable> toRows(List<MealPlanRecipe> recipes) {
		// Numbers the recipes, so that their order can be restored.
		return IntStream.range(0, recipes.size())
				.mapToObj(position -> {
					var row = new MealPlanRecipeEmbeddable();
					row.setRecipeId(recipes.get(position).id());
					row.setPosition(position);
					return row;
				})
				.toList();
	}

}
