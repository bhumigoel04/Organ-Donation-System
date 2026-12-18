package lifelink;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Opens the MySQL connection. Defaults match a fresh XAMPP install (user root, no password). */
public class Db {
    static final String URL = System.getenv().getOrDefault("LIFELINK_DB_URL",
            "jdbc:mysql://localhost:3306/lifelink_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata");
    static final String USER = System.getenv().getOrDefault("LIFELINK_DB_USER", "root");
    static final String PASSWORD = System.getenv().getOrDefault("LIFELINK_DB_PASSWORD", "");

    public static Connection get() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
