package sers.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

import sers.data.Database;
import sers.data.GradeData;
import sers.model.ClassList;
import sers.model.ClassMember;
import sers.model.EnrolledCourse;
import sers.model.GradeChange;
import sers.model.Grades;
import sers.model.Teacher;
import sers.model.Term;

/**
 * The classes and grades somebody may see and change: all of them for the administrator, only their own for a teacher.
 * Whose class it is gets checked every time, because the administrator can change that while the teacher is signed in.
 *
 * A class belongs to the teacher of its course. Only when every grade is in does it stay with whoever gave the grades,
 * so a new teacher of the course cannot change the classes of the one before.
 */
public final class GradeBook {

	public static final GradeBook ADMIN = new GradeBook(null);

	private final Integer teacherID; // null for the administrator

	private GradeBook(Integer teacherID) {
		this.teacherID = teacherID;
	}

	public static GradeBook of(Teacher teacher) {
		return new GradeBook(teacher.id());
	}

	private <T> T read(Database.Work<T> work) throws SQLException {
		return Database.read(con -> {
			checkAccount(con);
			return work.run(con);
		});
	}

	private void checkAccount(Connection con) throws SQLException {
		if (teacherID != null) {
			TeacherService.active(con, teacherID);
		}
	}

	/** Semesters that have enrolled students, newest first. */
	public List<Term> terms() throws SQLException {
		return read(con -> GradeData.terms(con, teacherID));
	}

	/** The classes of one semester, or of all of them, newest first, if the term is null. */
	public List<ClassList> classes(Term term) throws SQLException {
		return read(con -> GradeData.classes(con, term, teacherID));
	}

	public List<ClassMember> members(int courseID, Term term) throws SQLException {
		return read(con -> {
			if (teacherID != null && GradeData.classes(con, term, teacherID).stream().noneMatch(c -> c.course().id() == courseID)) {
				throw notYours();
			}
			return GradeData.members(con, courseID, term);
		});
	}

	private static RuleException notYours() {
		return new RuleException("This is not one of your classes any more. Press F5 to see your classes.");
	}

	/** Saves all of these grades or none. An empty grade removes it. */
	public void save(List<GradeChange> changes) throws SQLException {
		Database.inTransaction(con -> {
			checkAccount(con);
			for (GradeChange change : changes) { // all of them first, because saving can change whose class it is
				if (teacherID != null && !GradeData.isInClassOf(con, change.enrolledCourseID(), teacherID)) {
					throw notYours();
				}
			}
			for (GradeChange change : changes) {
				String grade = clean(change.after());
				if (grade != null && !Grades.ALL.contains(grade)) {
					throw new RuleException(grade + " is not a grade. Please use " + String.join(", ", Grades.ALL) + ".");
				}
				ClassMember now = GradeData.lock(con, change.enrolledCourseID());
				if (now == null || !now.status().equals(EnrolledCourse.ACTIVE)) {
					throw new RuleException("Nothing was saved, because a student in this class dropped it or asked to. "
							+ (teacherID == null ? "Please check Drop Requests first." : "The administrator has to decide about that first."));
				}
				if (!Objects.equals(now.grade(), clean(change.before()))) {
					throw new RuleException("Nothing was saved, because somebody else just changed the grade of " + now.student().lastFirst()
							+ ". Press F5 to see it, then enter your grades again.");
				}
				GradeData.save(con, change.enrolledCourseID(), grade, teacherID);
			}
			return null;
		});
	}

	private static String clean(String grade) {
		return grade == null || grade.isBlank() ? null : grade.trim();
	}
}
