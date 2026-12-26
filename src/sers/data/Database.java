package sers.data;

import sers.util.AppConfig;

import java.awt.Component;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javax.swing.JOptionPane;

/**
 * The only class that opens database connections. Every method closes what it opened, and values always
 * go in as parameters (the ? marks), never glued into the SQL text.
 */
public final class Database {

	public interface RowReader<T> {
		T read(ResultSet rs) throws SQLException;
	}

	public interface Work<T> {
		T run(Connection con) throws SQLException;
	}

	private Database() {
	}

	public static Connection connect() throws SQLException {
		return DriverManager.getConnection(
				AppConfig.get("db.url", "jdbc:postgresql://localhost:5432/FinalProjectOOP"),
				AppConfig.get("db.user", "postgres"),
				AppConfig.get("db.password", ""));
	}

	/** Runs a SELECT and hands the whole result to the reader. */
	public static <T> T query(String sql, RowReader<T> reader, Object... params) throws SQLException {
		try (Connection con = connect()) {
			return query(con, sql, reader, params);
		}
	}

	public static <T> T query(Connection con, String sql, RowReader<T> reader, Object... params) throws SQLException {
		try (PreparedStatement pst = prepare(con, sql, params); ResultSet rs = pst.executeQuery()) {
			return reader.read(rs);
		}
	}

	/** Runs a SELECT COUNT(...) style query and returns its single number. */
	public static int number(String sql, Object... params) throws SQLException {
		return query(sql, rs -> rs.next() ? rs.getInt(1) : 0, params);
	}

	/** Runs an INSERT, UPDATE or DELETE and returns how many rows changed. */
	public static int update(String sql, Object... params) throws SQLException {
		try (Connection con = connect()) {
			return update(con, sql, params);
		}
	}

	public static int update(Connection con, String sql, Object... params) throws SQLException {
		try (PreparedStatement pst = prepare(con, sql, params)) {
			return pst.executeUpdate();
		}
	}

	/** Runs several statements as one unit: either all of them are saved or none are. */
	public static <T> T inTransaction(Work<T> work) throws SQLException {
		try (Connection con = connect()) {
			con.setAutoCommit(false);
			try {
				T result = work.run(con);
				con.commit();
				return result;
			} catch (SQLException | RuntimeException e) {
				con.rollback();
				throw e;
			}
		}
	}

	private static PreparedStatement prepare(Connection con, String sql, Object... params) throws SQLException {
		PreparedStatement pst = con.prepareStatement(sql);
		for (int i = 0; i < params.length; i++) {
			pst.setObject(i + 1, params[i]);
		}
		return pst;
	}

	/** Tells the user what went wrong instead of failing silently. */
	public static void showError(Component parent, SQLException e) {
		e.printStackTrace();
		String state = e.getSQLState() == null ? "" : e.getSQLState();
		String message;
		if (state.startsWith("08")) {
			message = "Cannot reach the database. Is PostgreSQL running?";
		} else if (state.startsWith("28") || state.equals("3D000")) {
			message = "Cannot sign in to the database. Please check config.properties.";
		} else if (state.equals("42P01") || state.equals("42703") || state.equals("22001")) {
			message = "The database is not set up for this version. Please run the script in the database folder (see README).";
		} else {
			message = "Database error: " + e.getMessage();
		}
		JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
	}
}
