package cz.pulec.doma.adapters.in.web.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.security.oauth2.client.autoconfigure.OAuth2ClientProperties;
import org.springframework.boot.security.oauth2.client.autoconfigure.OAuth2ClientPropertiesMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;

/**
 * Registers Google only when its client ID is set. Spring Boot properties alone cannot do that, an empty client ID
 * would stop the application from starting.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty("DOMA_GOOGLE_CLIENT_ID")
@EnableConfigurationProperties(OAuth2ClientProperties.class)
class GoogleClientConfiguration {

	static final String REGISTRATION_ID = "google";
	static final String SIGN_IN_PATH = "/api/auth/google";
	static final String CALLBACK_PATH = SIGN_IN_PATH + "/callback";

	@Bean
	ClientRegistrationRepository clientRegistrationRepository(OAuth2ClientProperties configured,
			@Value("${DOMA_GOOGLE_CLIENT_ID}") String clientId,
			@Value("${DOMA_GOOGLE_CLIENT_SECRET}") String clientSecret) {
		var google = new OAuth2ClientProperties.Registration();
		google.setClientId(clientId);
		google.setClientSecret(clientSecret);
		google.setRedirectUri("{baseUrl}" + CALLBACK_PATH);

		var properties = new OAuth2ClientProperties();
		properties.getRegistration().put(REGISTRATION_ID, google);
		// Keeps the Google addresses configurable, tests point them to a fake Google.
		properties.getProvider().putAll(configured.getProvider());
		var registrations = new OAuth2ClientPropertiesMapper(properties).asClientRegistrations();
		return new InMemoryClientRegistrationRepository(registrations.get(REGISTRATION_ID));
	}

}
