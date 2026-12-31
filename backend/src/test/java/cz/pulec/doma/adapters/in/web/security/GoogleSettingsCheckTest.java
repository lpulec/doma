package cz.pulec.doma.adapters.in.web.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class GoogleSettingsCheckTest {

	private final ApplicationContextRunner application = new ApplicationContextRunner()
			.withUserConfiguration(GoogleSettingsCheck.class);

	@Test
	@DisplayName("The one where the application does not start in production without the Google settings.")
	void productionRequiresGoogle() {
		application.withPropertyValues("DOMA_GOOGLE_CLIENT_ID=").run(context -> {
			assertThat(context).hasFailed();
			assertThat(context.getStartupFailure()).rootCause().hasMessageContaining("DOMA_GOOGLE_CLIENT_ID");
		});
	}

}
