package cz.pulec.doma.adapters.out.persistence;

import jakarta.persistence.Embeddable;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Embeddable
@Getter
@Setter
public class MealPlanRecipeEmbeddable {

	private UUID recipeId;

	private int position;

}
