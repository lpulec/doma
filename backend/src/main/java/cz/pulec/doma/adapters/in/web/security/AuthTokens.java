package cz.pulec.doma.adapters.in.web.security;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Signed tokens that identify the signed-in user. */
public class AuthTokens {

	private static final MacAlgorithm ALGORITHM = MacAlgorithm.HS256;
	static final Duration VALIDITY = Duration.ofDays(7);

	private final Clock clock;
	private final JwtEncoder encoder;
	private final JwtDecoder decoder;

	public AuthTokens(SecretKey key, Clock clock) {
		Objects.requireNonNull(key, "key");
		this.clock = Objects.requireNonNull(clock, "clock");
		encoder = NimbusJwtEncoder.withSecretKey(key).algorithm(ALGORITHM).build();
		decoder = decoder(key, clock);
	}

	public String issue(UUID userId) {
		Objects.requireNonNull(userId, "userId");
		var now = clock.instant();
		var claims = JwtClaimsSet.builder()
				.subject(userId.toString())
				.issuedAt(now)
				.expiresAt(now.plus(VALIDITY))
				.build();
		return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(ALGORITHM).build(), claims)).getTokenValue();
	}

	/** Returns the user, or nothing when the token has expired or this application did not sign it. */
	public Optional<UUID> readUserId(String token) {
		Objects.requireNonNull(token, "token");
		try {
			return Optional.of(UUID.fromString(decoder.decode(token).getSubject()));
		} catch (BadJwtException e) {
			return Optional.empty();
		}
	}

	private static JwtDecoder decoder(SecretKey key, Clock clock) {
		// The same servers issue and read the tokens, so no tolerance for different clocks is needed.
		var expiryValidator = new JwtTimestampValidator(Duration.ZERO);
		expiryValidator.setClock(clock);
		var decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(ALGORITHM).build();
		decoder.setJwtValidator(expiryValidator);
		return decoder;
	}

}
