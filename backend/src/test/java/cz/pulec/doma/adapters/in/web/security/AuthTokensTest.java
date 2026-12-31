package cz.pulec.doma.adapters.in.web.security;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AuthTokensTest {

	private static final Instant NOW = Instant.parse("2027-01-04T08:00:00Z");

	private final AuthTokens authTokens = authTokensAt(NOW);

	@Test
	@DisplayName("The one where a token issued for Jana's account identifies the same account when read back.")
	void issuedTokenIdentifiesSameAccount() {
		var userId = UUID.randomUUID();

		var token = authTokens.issue(userId);

		assertThat(authTokens.readUserId(token)).contains(userId);
	}

	@Test
	@DisplayName("The one where Petr returns after more than 7 days and has to sign in again.")
	void tokenExpiresAfterSevenDays() {
		var userId = UUID.randomUUID();
		var token = authTokens.issue(userId);
		var expiry = NOW.plus(Duration.ofDays(7));

		assertThat(authTokensAt(expiry).readUserId(token)).contains(userId);
		assertThat(authTokensAt(expiry.plusSeconds(1)).readUserId(token)).isEmpty();
	}

	@Test
	@DisplayName("The one where someone alters the token or signs it with a different key and is not signed in.")
	void forgedTokenIdentifiesNobody() {
		var ownToken = authTokens.issue(UUID.randomUUID()).split("\\.");
		var otherToken = authTokens.issue(UUID.randomUUID()).split("\\.");
		var alteredToken = String.join(".", ownToken[0], otherToken[1], ownToken[2]);
		var foreignToken = authTokens("different-secret-with-32-bytes-or-more", NOW).issue(UUID.randomUUID());

		assertThat(authTokens.readUserId(alteredToken)).isEmpty();
		assertThat(authTokens.readUserId(foreignToken)).isEmpty();
	}

	private static AuthTokens authTokensAt(Instant now) {
		return authTokens("test-secret-with-at-least-32-bytes", now);
	}

	private static AuthTokens authTokens(String secret, Instant now) {
		var key = new SecretKeySpec(secret.getBytes(UTF_8), "HmacSHA256");
		return new AuthTokens(key, Clock.fixed(now, ZoneOffset.UTC));
	}

}
