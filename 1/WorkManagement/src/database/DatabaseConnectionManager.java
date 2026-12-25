package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConnectionManager {
    private static final DatabaseConnectionManager INSTANCE = new DatabaseConnectionManager();

    private String url;
    private String user;
    private String password;
    private boolean initialized;

    private DatabaseConnectionManager() {}

    public static DatabaseConnectionManager getInstance() {
        return INSTANCE;
    }

    public synchronized void initialize(String url, String user, String password) {
        if (initialized) {
            return;
        }
        if (url == null
                || url.isBlank()
                || user == null
                || user.isBlank()
                || password == null
                || password.isBlank()) {
            throw new IllegalArgumentException("Укажите адрес БД, пользователя и пароль в .env.");
        }
        this.url = url;
        this.user = user;
        this.password = password;
        initialized = true;
    }

    public synchronized Connection getConnection() throws SQLException {
        if (!initialized) {
            throw new IllegalStateException(
                    "Сначала настройте подключение к БД через initialize().");
        }
        return DriverManager.getConnection(url, user, password);
    }
}
