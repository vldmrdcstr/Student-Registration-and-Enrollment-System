package sers.service;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PasswordsTest {

	@Test
	void hashesAndChecksPasswords() {
		String stored = Passwords.hash("correct horse".toCharArray());
		assertFalse(stored.contains("correct"));
		assertTrue(Passwords.matches("correct horse".toCharArray(), stored));
		assertFalse(Passwords.matches("Correct horse".toCharArray(), stored));
		assertFalse(Passwords.matches("x".toCharArray(), null));
		assertNotEquals(stored, Passwords.hash("correct horse".toCharArray()), "every hash has its own salt");
	}

	@Test
	void stillAcceptsPasswordsFromTheOriginalApp() {
		assertTrue(Passwords.isPlainText("Reyes123"));
		assertTrue(Passwords.matches("Reyes123".toCharArray(), "Reyes123"));
	}
}
