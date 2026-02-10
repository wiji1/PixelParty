package dev.wiji.pixelparty.sql;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

public enum ConnectionInfo {

	PIXEL_PARTY(TableManager.plugin.getConfigOption("sql-url"),
			TableManager.plugin.getConfigOption("sql-user"),
			TableManager.plugin.getConfigOption("sql-pass"),
			1000L * 60 * 60 * 24 * 30)
	;

	 public final String URL;
	 public final String USERNAME;
	 public final String PASSWORD;
	 public final long MAX_TIME;
	 private HikariDataSource dataSource;


	 ConnectionInfo(String URL, String USERNAME, String PASSWORD, long MAX_TIME) {
		 this.URL = URL;
		 this.USERNAME = USERNAME;
		 this.PASSWORD = PASSWORD;
		 this.MAX_TIME = MAX_TIME;

		 // Initialize HikariCP connection pool
		 initializeConnectionPool();
	 }

	 private void initializeConnectionPool() {
		 HikariConfig config = new HikariConfig();
		 config.setJdbcUrl(this.URL);
		 config.setUsername(this.USERNAME);
		 config.setPassword(this.PASSWORD);

		 config.setMaximumPoolSize(10);
		 config.setMinimumIdle(2);
		 config.setConnectionTimeout(1000 * 30);

		 config.setMaxLifetime(1000 * 60 * 30);
		 config.setIdleTimeout(1000 * 60 * 10);

		 config.setKeepaliveTime(1000 * 60 * 5);

		 config.setLeakDetectionThreshold(1000 * 60);

		 config.setConnectionTestQuery("SELECT 1");
		 config.setValidationTimeout(1000 * 3);

		 config.addDataSourceProperty("cachePrepStmts", "true");
		 config.addDataSourceProperty("prepStmtCacheSize", "250");
		 config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
		 config.addDataSourceProperty("useServerPrepStmts", "true");

		 config.addDataSourceProperty("autoReconnect", "true");
		 config.addDataSourceProperty("maxReconnects", "3");
		 config.addDataSourceProperty("initialTimeout", "2");

		 this.dataSource = new HikariDataSource(config);
	 }

	 public Connection getConnection() {
		 try {
			 return dataSource.getConnection();
		 } catch(SQLException e) {
			 throw new RuntimeException("Failed to get connection from pool", e);
		 }
	 }

	 public void shutdown() {
		 if(dataSource != null && !dataSource.isClosed()) dataSource.close();
	 }
}
