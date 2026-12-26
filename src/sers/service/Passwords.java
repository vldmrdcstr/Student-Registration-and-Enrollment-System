package sers.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Turns passwords into salted hashes, so nobody reading the database can see them. */
public final class Passwords {

	public static final int MIN_LENGTH = 8;

	private static final String PREFIX = "pbkdf2";
	private static final int ITERATIONS = 210_000;
	private static final SecureRandom RANDOM = new SecureRandom();
	private static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789"; // no 0/O, 1/l/I/o

	private Passwords() {
	}

	/** Returns "pbkdf2$iterations$salt$hash", ready to store. */
	public static String hash(char[] password) {
		byte[] salt = new byte[16];
		RANDOM.nextBytes(salt);
		Base64.Encoder encoder = Base64.getEncoder();
		return PREFIX + "$" + ITERATIONS + "$" + encoder.encodeToString(salt) + "$"
				+ encoder.encodeToString(derive(password, salt, ITERATIONS));
	}

	public static boolean matches(char[] password, String stored) {
		if (stored == null || stored.isEmpty()) {
			return false;
		}
		if (isPlainText(stored)) {
			return MessageDigest.isEqual(new String(password).getBytes(StandardCharsets.UTF_8),
					stored.getBytes(StandardCharsets.UTF_8));
		}
		String[] parts = stored.split("\\$");
		byte[] salt = Base64.getDecoder().decode(parts[2]);
		byte[] expected = Base64.getDecoder().decode(parts[3]);
		return MessageDigest.isEqual(derive(password, salt, Integer.parseInt(parts[1])), expected);
	}

	/** True for passwords saved by the original app, which should be replaced by a hash. */
	public static boolean isPlainText(String stored) {
		return !stored.startsWith(PREFIX + "$");
	}

	public static String randomPassword() {
		StringBuilder password = new StringBuilder();
		for (int i = 0; i < 12; i++) {
			password.append(LETTERS.charAt(RANDOM.nextInt(LETTERS.length())));
		}
		return password.toString();
	}

	public static String randomCode() {
		return String.valueOf(10000 + RANDOM.nextInt(90000));
	}

	private static byte[] derive(char[] password, byte[] salt, int iterations) {
		try {
			PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, 256);
			return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA512").generateSecret(spec).getEncoded();
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException(e);
		}
	}
}
