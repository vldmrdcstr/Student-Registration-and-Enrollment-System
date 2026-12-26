package sers.util;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

class ChecksTest {

	@Test
	void readsOnlyRealDates() {
		assertEquals(LocalDate.of(2004, 2, 29), Checks.date("02/29/2004"));
		assertNull(Checks.date("02/29/2005"));
		assertNull(Checks.date("2004-02-29"));
		assertEquals(-1, Checks.age(Checks.text(LocalDate.now().plusDays(1))));
		assertEquals(18, Checks.age(Checks.text(LocalDate.now().minusYears(18))));
		assertEquals(17, Checks.age(Checks.text(LocalDate.now().minusYears(18).plusDays(1))));
	}

	@Test
	void checksPhonesAndEmails() {
		for (String good : List.of("09123456789", "+63 912 345 6789", "(043) 123-4567")) {
			assertTrue(Checks.isPhone(good), good);
		}
		for (String bad : List.of("", "12345", "0912abc6789", "1234567890123456")) {
			assertFalse(Checks.isPhone(bad), bad);
		}
		assertTrue(Checks.isEmail("ana@example.com"));
		assertFalse(Checks.isEmail("ana@example"));
	}

	@Test
	void listsBlocks() {
		assertEquals(List.of("BSCpE 2104", "BSCpE 2105"), Names.blocks("Bachelor of Science in Computer Engineering", "2nd Year (Sophomore)"));
		assertEquals(List.of(), Names.blocks("", ""));
	}
}
