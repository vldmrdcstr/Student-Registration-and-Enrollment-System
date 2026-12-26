package sers.data;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.DriverManager;
import java.sql.SQLException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import sers.util.AppConfig;

class DatabaseTest {

	@BeforeEach
	void needsTestDatabase() {
		assumeTrue(AppConfig.get("db.url", "").endsWith("_test"), "not a test database");
	}

	/** PostgreSQL's number for the connection. A new connection has a new number. */
	private static int connection() throws SQLException {
		return Database.read(con -> Database.number(con, "SELECT pg_backend_pid()"));
	}

	private static int closedCourses() throws SQLException {
		return Database.read(con -> Database.number(con, "SELECT COUNT(*) FROM courses WHERE enrollmentstatus = 'Closed'"));
	}

	@Test
	void usesTheSameConnectionAgain() throws SQLException {
		int first = connection();
		assertEquals(first, connection());
		int second = Database.read(outer -> connection());
		assertNotEquals(first, second, "a connection in use is not shared");
	}

	@Test
	void replacesAConnectionThatWasCut() throws SQLException {
		int first = connection();
		try (var other = DriverManager.getConnection(AppConfig.get("db.url", ""), AppConfig.get("db.user", ""), AppConfig.get("db.password", ""))) {
			Database.number(other, "SELECT COUNT(pg_terminate_backend(?, 5000))", first);
		}
		assertNotEquals(first, connection());
	}

	@Test
	void savesNothingAfterAnErrorAndStillWorksAfterwards() throws SQLException {
		int before = closedCourses();
		assertThrows(IllegalStateException.class, () -> Database.inTransaction(con -> {
			Database.update(con, "UPDATE courses SET enrollmentstatus = 'Closed'");
			throw new IllegalStateException("something went wrong halfway");
		}));
		assertEquals(before, closedCourses());
		assertThrows(SQLException.class, () -> Database.inTransaction(con -> {
			Database.update(con, "UPDATE courses SET enrollmentstatus = 'Closed'");
			return Database.update(con, "UPDATE no_such_table SET x = 1");
		}));
		assertEquals(before, closedCourses());
		boolean ready = Database.read(con -> con.getAutoCommit());
		assertTrue(ready, "ready for the next action");
	}
}
