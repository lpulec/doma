package cz.pulec.doma.adapters.out.persistence;

import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Embeddable
@Getter
@Setter
public class IngredientEmbeddable {

	private String name;

	private BigDecimal amount;

	private String unit;

}
