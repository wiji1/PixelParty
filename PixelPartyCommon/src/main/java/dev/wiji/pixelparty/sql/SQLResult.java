package dev.wiji.pixelparty.sql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class SQLResult implements AutoCloseable {
	private final Connection connection;
	private final PreparedStatement statement;
	private final ResultSet resultSet;

	public SQLResult(Connection connection, PreparedStatement statement, ResultSet resultSet) {
		this.connection = connection;
		this.statement = statement;
		this.resultSet = resultSet;
	}

	public ResultSet getResultSet() {
		return resultSet;
	}

	public boolean next() throws SQLException {
		return resultSet.next();
	}

	@Override
	public void close() {
		SQLTable.handleSqlClose(resultSet, statement);

		try {
			if (connection != null && !connection.isClosed()) connection.close();
		} catch (SQLException e) {
			System.err.println("Error closing Connection: " + e.getMessage());
		}
	}
}
