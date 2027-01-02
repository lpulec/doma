package cz.pulec.doma.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class RecipePropertiesTest {

	private final ApplicationContextRunner application = new ApplicationContextRunner()
			.withUserConfiguration(Configured.class);

	@Test
	@DisplayName("The one where no unit of ingredients is configured and the application does not start.")
	void emptyListOfUnitsStopsTheStart() {
		application.run(context -> assertThat(context).hasFailed());
	}

	@EnableConfigurationProperties(RecipeProperties.class)
	static class Configured {
	}

}
