package sers.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class TermTest {

	@Test
	void checksSchoolYears() {
		assertTrue(Term.isSchoolYear("2026-2027"));
		for (String bad : new String[] { "2026-2028", "2027-2026", "26-27", "2026", "" }) {
			assertFalse(Term.isSchoolYear(bad), bad);
		}
	}

	@Test
	void putsSemestersInOrder() {
		Term first = new Term("2024-2025", Term.FIRST), second = new Term("2024-2025", Term.SECOND), next = new Term("2025-2026", Term.FIRST);
		assertTrue(first.compareTo(second) < 0);
		assertTrue(second.compareTo(next) < 0);
		assertEquals(0, first.compareTo(new Term("2024-2025", Term.FIRST)));
	}

	@Test
	void enrollmentIsOpenOnItsFirstAndLastDay() {
		LocalDate opens = LocalDate.of(2026, 7, 1), closes = LocalDate.of(2026, 7, 31);
		Settings s = new Settings(new Term("2026-2027", Term.FIRST), opens, closes, null, 25);
		assertNotNull(s.closedReason(opens.minusDays(1)));
		assertNull(s.closedReason(opens));
		assertNull(s.closedReason(closes));
		assertNotNull(s.closedReason(closes.plusDays(1)));
		assertNull(new Settings(s.term(), null, null, null, 25).closedReason(opens));
	}
}
