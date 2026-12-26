package sers.data;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import sers.util.AppConfig;

/**
 * Opens and closes database connections. Values always go in as parameters (the ? marks), never glued
 * into the SQL text.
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

	private static Connection connect() throws SQLException {
		return DriverManager.getConnection(
				AppConfig.get("db.url", "jdbc:postgresql://localhost:5432/FinalProjectOOP"),
				AppConfig.get("db.user", "postgres"),
				AppConfig.get("db.password", ""));
	}

	/** For reading: runs the work on one connection and closes it. */
	public static <T> T read(Work<T> work) throws SQLException {
		try (Connection con = connect()) {
			return work.run(con);
		}
	}

	/** For changing things: either everything is saved or, after any error, nothing is. */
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

	/** One object per row. */
	static <T> List<T> list(Connection con, String sql, RowReader<T> reader, Object... params) throws SQLException {
		try (PreparedStatement pst = prepare(con, sql, params); ResultSet rs = pst.executeQuery()) {
			List<T> rows = new ArrayList<>();
			while (rs.next()) {
				rows.add(reader.read(rs));
			}
			return rows;
		}
	}

	/** The first row, or null if there is none. */
	static <T> T one(Connection con, String sql, RowReader<T> reader, Object... params) throws SQLException {
		List<T> rows = list(con, sql, reader, params);
		return rows.isEmpty() ? null : rows.get(0);
	}

	/** The single number a SELECT COUNT(...) style query returns. */
	static int number(Connection con, String sql, Object... params) throws SQLException {
		return one(con, sql, rs -> rs.getInt(1), params);
	}

	/** Runs an INSERT, UPDATE or DELETE and returns how many rows changed. */
	static int update(Connection con, String sql, Object... params) throws SQLException {
		try (PreparedStatement pst = prepare(con, sql, params)) {
			return pst.executeUpdate();
		}
	}

	private static PreparedStatement prepare(Connection con, String sql, Object... params) throws SQLException {
		PreparedStatement pst = con.prepareStatement(sql);
		for (int i = 0; i < params.length; i++) {
			pst.setObject(i + 1, params[i]);
		}
		return pst;
	}
}
