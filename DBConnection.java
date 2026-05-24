package com.mathapp.db;

import com.mathapp.util.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.logging.Level;
import java.util.logging.Logger;


public class DBConnection {

    private static final Logger LOGGER =
            Logger.getLogger(DBConnection.class.getName());

    private static DBConnection instance;

    public static synchronized DBConnection getInstance() {
        if (instance == null) {
            instance = new DBConnection();
        }
        return instance;
    }

    // Pool state
    private final Deque<Connection> pool;
    private final int               poolSize;
    private final String            url;
    private final String            username;
    private final String            password;

    private DBConnection() {
        this.url      = AppConfig.getDbUrl();
        this.username = AppConfig.getDbUsername();
        this.password = AppConfig.getDbPassword();
        this.poolSize = AppConfig.getDbPoolSize();
        this.pool     = new ArrayDeque<>(poolSize);

        initPool();
    }

    private void initPool() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            LOGGER.severe("MySQL JDBC driver not found. Add mysql-connector-j to pom.xml.");
            return;
        }

        for (int i = 0; i < poolSize; i++) {
            try {
                pool.push(openConnection());
                LOGGER.info("DB connection " + (i + 1) + "/" + poolSize + " opened.");
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING,
                        "Could not open DB connection " + (i + 1) + "/" + poolSize +
                                ". Check MySQL is running and credentials in config.properties.", e);
            }
        }

        if (pool.isEmpty()) {
            LOGGER.severe(
                    "DB pool initialisation failed — no connections could be opened. " +
                            "The app will start but database operations will fail. " +
                            "Check: MySQL is running, db.url/username/password in config.properties.");
        } else {
            LOGGER.info("DB pool ready with " + pool.size() + "/" + poolSize + " connections.");
        }
    }

    public synchronized Connection getConnection() throws SQLException {
        if (pool.isEmpty()) {
            // tries to open a fresh connection before giving up :(
            try {
                Connection fresh = openConnection();
                LOGGER.info("Opened on-demand DB connection.");
                return fresh;
            } catch (SQLException e) {
                throw new SQLException(
                        "Cannot connect to database. Ensure MySQL is running at: " + url +
                                " with user: " + username, e);
            }
        }

        Connection conn = pool.pop();

        // replace stale / closed connections transparently
        if (!isAlive(conn)) {
            LOGGER.warning("Stale connection detected — replacing.");
            conn = openConnection();
        }

        return conn;
    }

    public synchronized void releaseConnection(Connection conn) {
        if (conn != null) {
            pool.push(conn);
            notifyAll();
        }
    }

    public synchronized void shutdown() {
        for (Connection conn : pool) {
            try {
                if (conn != null && !conn.isClosed()) conn.close();
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING, "Error closing connection during shutdown.", e);
            }
        }
        pool.clear();
        LOGGER.info("DB connection pool shut down.");
    }

    private Connection openConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(url, username, password);
        conn.setAutoCommit(true);
        return conn;
    }

    private boolean isAlive(Connection conn) {
        try {
            return conn != null && !conn.isClosed() && conn.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }
}
