package cz.pulec.doma.adapters.in.web.security;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Objects;
import java.util.Optional;
import javax.crypto.Cipher;
import javax.crypto.KDF;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.HKDFParameterSpec;

/** Encrypts cookie values with AES-GCM, which also detects any change of the value. */
class CookieCipher {

	private static final String ALGORITHM = "AES/GCM/NoPadding";
	private static final int NONCE_BYTES = 12;
	private static final int TAG_BITS = 128;
	private static final int KEY_BYTES = 32;

	private final SecureRandom random = new SecureRandom();
	private final SecretKey key;

	/** The purpose separates keys derived from the same secret. */
	CookieCipher(byte[] secret, String purpose) {
		Objects.requireNonNull(secret, "secret");
		Objects.requireNonNull(purpose, "purpose");
		try {
			var parameters = HKDFParameterSpec.ofExtract().addIKM(secret)
					.thenExpand(purpose.getBytes(UTF_8), KEY_BYTES);
			key = KDF.getInstance("HKDF-SHA256").deriveKey("AES", parameters);
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("Cannot derive the cookie key", e);
		}
	}

	String encrypt(byte[] content) {
		var nonce = new byte[NONCE_BYTES];
		random.nextBytes(nonce);
		try {
			var cipher = Cipher.getInstance(ALGORITHM);
			cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, nonce));
			var encrypted = cipher.doFinal(content);
			var value = ByteBuffer.allocate(nonce.length + encrypted.length).put(nonce).put(encrypted).array();
			return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("Cannot encrypt the cookie", e);
		}
	}

	/** Returns nothing when the value was not encrypted with this key or was altered. */
	Optional<byte[]> decrypt(String value) {
		try {
			var bytes = Base64.getUrlDecoder().decode(value);
			var cipher = Cipher.getInstance(ALGORITHM);
			cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, bytes, 0, NONCE_BYTES));
			return Optional.of(cipher.doFinal(bytes, NONCE_BYTES, bytes.length - NONCE_BYTES));
		} catch (GeneralSecurityException | IllegalArgumentException e) {
			return Optional.empty();
		}
	}

}
