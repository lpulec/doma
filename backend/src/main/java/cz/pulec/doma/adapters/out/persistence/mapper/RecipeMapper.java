package cz.pulec.doma.adapters.out.persistence.mapper;

import java.util.List;
import cz.pulec.doma.domain.model.Ingredient;
import cz.pulec.doma.adapters.out.persistence.IngredientEmbeddable;
import cz.pulec.doma.adapters.out.persistence.LabelEntity;
import cz.pulec.doma.adapters.out.persistence.RecipeEntity;
import cz.pulec.doma.domain.model.Recipe;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface RecipeMapper {

	@Mapping(target = "details", source = "entity")
	Recipe toDomain(RecipeEntity entity);

	@Mapping(target = ".", source = "details")
	@Mapping(target = "version", ignore = true)
	@Mapping(target = "labels", ignore = true)
	RecipeEntity toEntity(Recipe recipe);

	@Mapping(target = ".", source = "details")
	@Mapping(target = "version", ignore = true)
	@Mapping(target = "labels", ignore = true)
	void updateEntity(Recipe recipe, @MappingTarget RecipeEntity entity);

	List<Ingredient> toIngredients(List<IngredientEmbeddable> ingredients);

	default String toLabelName(LabelEntity label) {
		return label.getName();
	}

}
