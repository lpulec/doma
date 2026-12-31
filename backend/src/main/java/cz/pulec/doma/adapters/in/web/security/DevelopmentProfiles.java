package cz.pulec.doma.adapters.in.web.security;

import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

/** Profiles where the application runs without HTTPS and without secrets. */
final class DevelopmentProfiles {

	private DevelopmentProfiles() {
	}

	static boolean areActive(Environment environment) {
		return environment.acceptsProfiles(Profiles.of("local", "test"));
	}

}
