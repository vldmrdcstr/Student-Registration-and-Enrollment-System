package sers.service;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import sers.model.Enrollment;
import sers.model.Student;

/** What the application form and the profile accept. */
class FormRulesTest extends RulesTestBase {

	private Map<String, String> with(String... changes) {
		Map<String, String> form = form("Regular", YEAR1);
		for (int i = 0; i < changes.length; i += 2) {
			form.put(changes[i], changes[i + 1]);
		}
		return form;
	}

	@Test
	void aCompleteFormHasNoProblems() {
		assertEquals(Map.of(), RegistrationService.checkPerson(with()));
		assertEquals(Map.of(), RegistrationService.checkFamilyAndSchool(with()));
		assertEquals(Map.of(), RegistrationService.checkProgram(with()));
	}

	@Test
	void onlyTheMiddleNameMayBeEmpty() {
		Set<String> all = Set.of("fname", "lname", "dob", "gender", "nationality", "permadd", "curradd", "email", "phone");
		assertEquals(all, RegistrationService.checkPerson(Map.of()).keySet());
		assertEquals(all, RegistrationService.checkPerson(Map.of("fname", " ", "email", "")).keySet());
	}

	@Test
	void datesEmailsAndPhonesHaveToBeReal() {
		for (String date : List.of("13/45/2004", "02/29/2005", "2004-02-29", "01/01/2024", "01/01/1850")) {
			assertEquals(Set.of("dob"), RegistrationService.checkPerson(with("dob", date)).keySet(), date);
		}
		assertEquals(Set.of("email", "phone"), RegistrationService.checkPerson(with("email", "ana", "phone", "call me")).keySet());
		assertEquals(Set.of("schemail", "schphone", "parphone"), RegistrationService
				.checkFamilyAndSchool(with("schemail", "school", "schphone", "none", "parphone", "x")).keySet());
	}

	@Test
	void textThatDoesNotFitInTheDatabaseIsFoundBeforeSending() {
		String long100 = "x".repeat(101), long255 = "x".repeat(256);
		assertEquals(Set.of("fname", "mname", "permadd"),
				RegistrationService.checkPerson(with("fname", long100, "mname", long100, "permadd", long255)).keySet());
		assertEquals(Set.of("father", "schadd"), RegistrationService.checkFamilyAndSchool(with("father", long255, "schadd", long255)).keySet());
	}

	@Test
	void oneParentOrGuardianIsEnough() {
		assertEquals(Set.of("father"), RegistrationService.checkFamilyAndSchool(with("mother", "")).keySet());
		assertEquals(Map.of(), RegistrationService.checkFamilyAndSchool(with("mother", "", "father", "Jose Person")));
		assertEquals(Set.of("relationship"), RegistrationService.checkFamilyAndSchool(with("mother", "", "guardian", "Rosa Cruz")).keySet());
		assertEquals(Map.of(), RegistrationService.checkFamilyAndSchool(with("mother", "", "guardian", "Rosa Cruz", "relationship", "Aunt")));
	}

	@Test
	void regularStudentsNeedABlockOfTheirOwnYear() {
		assertEquals(Set.of("program", "yearlvl", "type"), RegistrationService.checkProgram(Map.of()).keySet());
		assertEquals(Set.of("block"), RegistrationService.checkProgram(with("block", "")).keySet());
		assertEquals(Set.of("block"), RegistrationService.checkProgram(with("block", "BSIT 2104")).keySet());
		assertEquals(Map.of(), RegistrationService.checkProgram(with("type", Enrollment.IRREGULAR, "block", "N/A")));
	}

	@Test
	void theRulesAreCheckedAgainWhenSending() throws SQLException {
		refused("real date", () -> RegistrationService.register(with("dob", "13/45/2004"), 0));
		refused("at least one parent", () -> RegistrationService.register(with("mother", ""), 0));
		refused("choose a block", () -> RegistrationService.register(with("block", "BSIT 9999"), 0));
		assertEquals(0, EnrollmentService.list(Enrollment.PENDING, ALL).size());
	}

	@Test
	void aProfileIsCheckedTheSameWay() throws SQLException {
		Student s = regular();
		assertEquals(Map.of(), StudentService.checkProfile(s));
		Student wrong = new Student(s.id(), s.studentID(), "", "", "Cruz", "13/45/2004", "ana", "", s.program());
		assertEquals(Set.of("fname", "dob", "email", "phone"), StudentService.checkProfile(wrong).keySet());
		assertThrows(RuleException.class, () -> StudentService.saveProfile(wrong));
		assertEquals(s, StudentService.find(s.studentID()));
	}
}
