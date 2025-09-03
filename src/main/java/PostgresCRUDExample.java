import java.io.IOException;
import java.io.InputStream;
import java.sql.*;
import java.util.Properties;

public class PostgresCRUDExample {

    public class Config {
        private static final Properties properties = new Properties();

        static {
            try (InputStream input = Config.class.getClassLoader()
                    .getResourceAsStream("application.properties")) {
                if (input == null) {
                    throw new RuntimeException("Файл application.properties не найден");
                }
                properties.load(input);
            } catch (IOException e) {
                throw new RuntimeException("Ошибка загрузки настроек", e);
            }
        }

        public static String get(String key) {
            return properties.getProperty(key);
        }
    }




    // Параметры подключения
    private static final String URL = Config.get("db.url");
    private static final String USER = Config.get("db.user");
    private static final String PASSWORD = Config.get("db.password");

    public static void main(String[] args) {
        // Создаём таблицу (если ещё не создана)
        createTableIfNotExists();

        // 1. Добавить запись
        long userId = insertUser("Marat", "marat@example.com");

        // 2. Прочитать все записи
        selectAllUsers();

        // 3. Удалить запись
        deleteUser(userId);

        // 4. Проверим, что удалили
        selectAllUsers();
    }

    // Создаём таблицу, если её нет
    private static void createTableIfNotExists() {
        String sql = "CREATE TABLE IF NOT EXISTS users (" +
                "id SERIAL PRIMARY KEY, " +
                "name VARCHAR(100) NOT NULL, " +
                "email VARCHAR(100) UNIQUE NOT NULL" +
                ")";

        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            System.out.println("✅ Таблица users готова.");
        } catch (SQLException e) {
            System.err.println("❌ Ошибка при создании таблицы: " + e.getMessage());
        }
    }

    // 1. Добавить пользователя и вернуть его ID
    private static long insertUser(String name, String email) {
        String sql = "INSERT INTO users (name, email) VALUES (?, ?)";
        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, name);
            pstmt.setString(2, email);

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows == 0) {
                throw new SQLException("Не удалось добавить запись.");
            }

            // Получаем сгенерированный ID
            try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    long id = generatedKeys.getLong(1);
                    System.out.println("✅ Добавлен пользователь: ID=" + id + ", " + name + " (" + email + ")");
                    return id;
                } else {
                    throw new SQLException("Не удалось получить ID новой записи.");
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Ошибка при добавлении: " + e.getMessage());
            return -1;
        }
    }

    // 2. Прочитать всех пользователей
    private static void selectAllUsers() {
        String sql = "SELECT id, name, email FROM users";
        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            System.out.println("📋 Список пользователей:");
            boolean found = false;
            while (rs.next()) {
                long id = rs.getLong("id");
                String name = rs.getString("name");
                String email = rs.getString("email");
                System.out.printf("  ID: %d, Имя: %s, Email: %s%n", id, name, email);
                found = true;
            }
            if (!found) {
                System.out.println("  (пусто)");
            }

        } catch (SQLException e) {
            System.err.println("❌ Ошибка при чтении: " + e.getMessage());
        }
    }

    // 3. Удалить пользователя по ID
    private static void deleteUser(long userId) {
        String sql = "DELETE FROM users WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, userId);
            int rowsDeleted = pstmt.executeUpdate();

            if (rowsDeleted > 0) {
                System.out.println("✅ Удалён пользователь с ID: " + userId);
            } else {
                System.out.println("❌ Пользователь с ID " + userId + " не найден.");
            }

        } catch (SQLException e) {
            System.err.println("❌ Ошибка при удалении: " + e.getMessage());
        }
    }
}