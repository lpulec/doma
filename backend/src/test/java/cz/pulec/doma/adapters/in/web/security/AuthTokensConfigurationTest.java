package cz.pulec.doma.adapters.in.web.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class AuthTokensConfigurationTest {

	private final ApplicationContextRunner application = new ApplicationContextRunner()
			.withUserConfiguration(AuthTokensConfiguration.class);

	@Test
	@DisplayName("The one where the application does not start in production without the secret.")
	void productionRequiresSecret() {
		application.withPropertyValues("DOMA_AUTH_SECRET=").run(context -> {
			assertThat(context).hasFailed();
			assertThat(context.getStartupFailure()).rootCause().hasMessageContaining("DOMA_AUTH_SECRET");
		});
	}

	@Test
	@DisplayName("The one where the application does not start with a secret of only 31 bytes.")
	void shortSecretIsRefused() {
		application.withPropertyValues("DOMA_AUTH_SECRET=" + "x".repeat(31)).run(context -> {
			assertThat(context).hasFailed();
			assertThat(context.getStartupFailure()).rootCause()
					.hasMessage("DOMA_AUTH_SECRET must have at least 32 bytes");
		});
	}

}
