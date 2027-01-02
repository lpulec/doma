package cz.pulec.doma.application.service;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** The units of ingredients, in the order in which they are offered. */
@ConfigurationProperties("doma.recipes")
@Validated
public record RecipeProperties(@NotEmpty List<String> units) {
}
