package sers.service;

import java.sql.SQLException;
import java.time.LocalDate;

import sers.data.Database;
import sers.data.SettingsData;
import sers.model.Activity;
import sers.model.Settings;
import sers.model.Term;
import sers.service.ActivityLog.By;
import sers.service.ActivityLog.Lines;
import sers.util.Checks;

/** The current semester, the enrollment dates and the unit limit. */
public final class SettingsService {

	private SettingsService() {
	}

	public static Settings current() throws SQLException {
		return Database.read(con -> {
			SettingsData.checkVersion(con);
			return SettingsData.load(con);
		});
	}

	/** The semester students can enroll in today. */
	public static Term openTerm() throws SQLException {
		return openTerm(current());
	}

	static Term openTerm(Settings settings) {
		String closed = settings.closedReason(LocalDate.now());
		if (closed != null) {
			throw new RuleException(closed);
		}
		return settings.term();
	}

	/** Checks what the administrator typed and saves it. */
	public static void save(String schoolYear, String semester, String opens, String closes, String dropUntil, String maxUnits)
			throws SQLException {
		if (!Term.isSchoolYear(schoolYear.trim())) {
			throw new RuleException("School year must look like 2026-2027.");
		}
		int units = Checks.amount(maxUnits);
		if (units < 1 || units > 60) {
			throw new RuleException("Most units per semester must be a number from 1 to 60.");
		}
		Settings settings = new Settings(new Term(schoolYear.trim(), semester), date("Enrollment opens", opens),
				date("Enrollment closes", closes), date("Last day to drop", dropUntil), units);
		if (settings.opens() != null && settings.closes() != null && settings.closes().isBefore(settings.opens())) {
			throw new RuleException("Enrollment cannot close before it opens.");
		}
		if (settings.opens() != null && settings.dropUntil() != null && settings.dropUntil().isBefore(settings.opens())) {
			throw new RuleException("The last day to drop cannot be before enrollment opens.");
		}
		Database.inTransaction(con -> {
			Settings old = SettingsData.load(con);
			SettingsData.save(con, settings);
			Lines changes = new Lines().change("Semester", old.term(), settings.term())
					.change("Enrollment opens", Settings.day(old.opens()), Settings.day(settings.opens()))
					.change("Enrollment closes", Settings.day(old.closes()), Settings.day(settings.closes()))
					.change("Last day to drop", Settings.day(old.dropUntil()), Settings.day(settings.dropUntil()))
					.change("Most units", old.maxUnits(), settings.maxUnits());
			if (!changes.isEmpty()) {
				ActivityLog.add(con, By.ADMIN, Activity.SETTINGS, "Changed the enrollment settings", "Enrollment settings", "", changes);
			}
			return null;
		});
	}

	private static LocalDate date(String label, String text) {
		if (text.isBlank()) {
			return null;
		}
		LocalDate date = Checks.date(text);
		if (date == null) {
			throw new RuleException(label + " must be a real date in MM/dd/yyyy format, or empty.");
		}
		return date;
	}
}
