package cz.pulec.doma.adapters.in.web.security;

/** The secret from which the keys of all sign-in cookies come, shared by all instances of the application. */
record AuthSecret(byte[] value) {

	/** HS256 needs a key at least as long as its 256-bit signature. */
	static final int MIN_BYTES = 32;

	AuthSecret {
		if (value.length < MIN_BYTES) {
			throw new IllegalArgumentException("DOMA_AUTH_SECRET must have at least " + MIN_BYTES + " bytes");
		}
	}

}
