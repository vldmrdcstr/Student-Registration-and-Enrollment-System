package sers.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TimeSlotTest {

	private static TimeSlot monday(String time) {
		return TimeSlot.parse("Monday", time);
	}

	@Test
	void readsBothStylesUsedInTheCourseList() {
		assertEquals("01:00 PM - 04:00 PM", monday("1:00pm - 4:00pm").time());
		assertEquals("10:00 AM - 12:00 PM", monday("10:00 AM - 12:00 PM").time());
	}

	@Test
	void refusesTimesThatMakeNoSense() {
		for (String bad : new String[] { null, "", "morning", "8:00 AM", "13:00 PM - 2:00 PM", "10:00 AM - 8:00 AM", "8:00 AM - 8:00 AM", "8 - 10" }) {
			assertNull(monday(bad), bad);
		}
	}

	@Test
	void findsOverlaps() {
		TimeSlot eightToTen = monday("08:00 AM - 10:00 AM");
		assertTrue(eightToTen.overlaps(monday("09:59 AM - 11:00 AM")), "even one minute counts");
		assertTrue(eightToTen.overlaps(monday("08:30 AM - 09:00 AM")), "one inside the other");
		assertFalse(eightToTen.overlaps(monday("10:00 AM - 12:00 PM")), "back to back is fine");
		assertFalse(eightToTen.overlaps(TimeSlot.parse("Tuesday", "08:00 AM - 10:00 AM")), "different days");
		assertFalse(eightToTen.overlaps(null));
	}
}
