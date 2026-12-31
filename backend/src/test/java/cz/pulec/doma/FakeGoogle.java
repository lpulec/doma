package cz.pulec.doma;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stands in for Google, the only external system of the sign-in. It serves the token, key and user info endpoints.
 */
final class FakeGoogle {

	static final String CLIENT_ID = "doma-test-client";

	private final Map<String, Account> accountsByCode = new ConcurrentHashMap<>();
	private final KeyPair keyPair = generateKeyPair();
	private final HttpServer server;

	FakeGoogle() {
		try {
			server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		server.createContext("/token", this::token);
		server.createContext("/jwks", exchange -> respond(exchange, jwks()));
		server.createContext("/userinfo", this::userInfo);
		server.start();
	}

	String url(String path) {
		return "http://localhost:" + server.getAddress().getPort() + path;
	}

	/** Records that the user consented and returns the authorization code Google would send back. */
	String authorize(String subject, String email, boolean emailVerified, String nonce) {
		var code = UUID.randomUUID().toString();
		accountsByCode.put(code, new Account(subject, email, emailVerified, nonce));
		return code;
	}

	private void token(HttpExchange exchange) throws IOException {
		var form = new String(exchange.getRequestBody().readAllBytes(), UTF_8);
		// The request is form encoded, only the authorization code matters here.
		var code = Arrays.stream(form.split("&"))
				.filter(pair -> pair.startsWith("code="))
				.map(pair -> URLDecoder.decode(pair.substring("code=".length()), UTF_8))
				.findFirst()
				.orElseThrow();
		respond(exchange, """
				{"access_token":"%s","token_type":"Bearer","expires_in":3600,"scope":"openid email profile",
				"id_token":"%s"}""".formatted(code, idToken(accountsByCode.get(code))));
	}

	private void userInfo(HttpExchange exchange) throws IOException {
		var accessToken = exchange.getRequestHeaders().getFirst("Authorization").substring("Bearer ".length());
		var account = accountsByCode.get(accessToken);
		respond(exchange, """
				{"sub":"%s","email":"%s","email_verified":%s}"""
				.formatted(account.subject(), account.email(), account.emailVerified()));
	}

	private String idToken(Account account) {
		var now = Instant.now().getEpochSecond();
		var header = """
				{"alg":"RS256","kid":"test"}""";
		var claims = """
				{"iss":"https://accounts.google.com","aud":"%s","sub":"%s","email":"%s","email_verified":%s,
				"nonce":"%s","iat":%d,"exp":%d}"""
				.formatted(CLIENT_ID, account.subject(), account.email(), account.emailVerified(), account.nonce(),
						now, now + 300);
		var content = base64(header.getBytes(UTF_8)) + "." + base64(claims.getBytes(UTF_8));
		try {
			var signature = Signature.getInstance("SHA256withRSA");
			signature.initSign(keyPair.getPrivate());
			signature.update(content.getBytes(UTF_8));
			return content + "." + base64(signature.sign());
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException(e);
		}
	}

	private String jwks() {
		var key = (RSAPublicKey) keyPair.getPublic();
		return """
				{"keys":[{"kty":"RSA","kid":"test","use":"sig","alg":"RS256","n":"%s","e":"%s"}]}"""
				.formatted(base64(unsigned(key.getModulus())), base64(unsigned(key.getPublicExponent())));
	}

	private static byte[] unsigned(BigInteger value) {
		var bytes = value.toByteArray();
		return bytes[0] == 0 ? Arrays.copyOfRange(bytes, 1, bytes.length) : bytes;
	}

	private static String base64(byte[] bytes) {
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private static void respond(HttpExchange exchange, String json) throws IOException {
		var body = json.getBytes(UTF_8);
		exchange.getResponseHeaders().set("Content-Type", "application/json");
		exchange.sendResponseHeaders(200, body.length);
		try (var stream = exchange.getResponseBody()) {
			stream.write(body);
		}
	}

	private static KeyPair generateKeyPair() {
		try {
			var generator = KeyPairGenerator.getInstance("RSA");
			generator.initialize(2048);
			return generator.generateKeyPair();
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException(e);
		}
	}

	private record Account(String subject, String email, boolean emailVerified, String nonce) {
	}

}
