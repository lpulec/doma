package cz.pulec.doma.adapters.in.web.security;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.time.Clock;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.keygen.KeyGenerators;

@Configuration(proxyBeanMethods = false)
class AuthTokensConfiguration {

	/** In development a random secret is enough, sign-ins then do not survive a restart. */
	@Bean
	AuthSecret authSecret(@Value("${DOMA_AUTH_SECRET:}") String secret, Environment environment) {
		if (!secret.isBlank()) {
			return new AuthSecret(secret.getBytes(UTF_8));
		}
		if (!DevelopmentProfiles.areActive(environment)) {
			throw new IllegalStateException("DOMA_AUTH_SECRET must be set outside the local and test profiles");
		}
		return new AuthSecret(KeyGenerators.secureRandom(AuthSecret.MIN_BYTES).generateKey());
	}

	@Bean
	AuthTokens authTokens(AuthSecret secret) {
		return new AuthTokens(new SecretKeySpec(secret.value(), "HmacSHA256"), Clock.systemUTC());
	}

}
