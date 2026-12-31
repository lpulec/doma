package cz.pulec.doma.adapters.in.web.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/** Google is the only way to sign in outside development, so the application must not start without it. */
@Configuration(proxyBeanMethods = false)
class GoogleSettingsCheck {

	GoogleSettingsCheck(@Value("${DOMA_GOOGLE_CLIENT_ID:}") String clientId, Environment environment) {
		if (clientId.isBlank() && !DevelopmentProfiles.areActive(environment)) {
			throw new IllegalStateException("DOMA_GOOGLE_CLIENT_ID and DOMA_GOOGLE_CLIENT_SECRET must be set "
					+ "outside the local and test profiles");
		}
	}

}
