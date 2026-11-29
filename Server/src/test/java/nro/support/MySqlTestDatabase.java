package nro.support;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;
import org.junit.Assume;

/** Opt-in integration tests. Only creates and drops its own randomly named schema. */
public final class MySqlTestDatabase implements AutoCloseable {
    private final String baseUrl, user, password;
    private final String schema = "nro_audit_" + UUID.randomUUID().toString().replace("-", "");

    public MySqlTestDatabase() throws SQLException {
        baseUrl = System.getenv("NRO_TEST_MYSQL_URL");
        Assume.assumeTrue("Set NRO_TEST_MYSQL_URL to a database server URL ending in /", baseUrl != null);
        if (!baseUrl.startsWith("jdbc:mysql://") || !baseUrl.endsWith("/"))
            throw new IllegalArgumentException("NRO_TEST_MYSQL_URL must identify a server, without a database or query");
        user = System.getenv("NRO_TEST_MYSQL_USER");
        password = System.getenv("NRO_TEST_MYSQL_PASSWORD");
        try (Connection con = connectServer(); var sql = con.createStatement()) {
            sql.execute("CREATE DATABASE `" + schema + "`");
            System.out.println("Isolated database integration: " + con.getMetaData().getDatabaseProductVersion());
        }
    }

    private Connection connectServer() throws SQLException {
        return DriverManager.getConnection(baseUrl + "?connectTimeout=10000&socketTimeout=20000", user, password);
    }

    public Connection connect() throws SQLException {
        return DriverManager.getConnection(baseUrl + schema + "?connectTimeout=10000&socketTimeout=20000", user, password);
    }

    @Override public void close() throws SQLException {
        try (Connection con = connectServer(); var sql = con.createStatement()) {
            sql.execute("DROP DATABASE `" + schema + "`");
        }
    }
}
