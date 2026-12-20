package ru.guu;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Хранение и общая проверка для ручного ввода и импорта.
public class UserRepository {
    private final String url;

    public UserRepository(String file) throws SQLException {
        url = "jdbc:sqlite:" + file;
        try (Connection c = DriverManager.getConnection(url); Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS users (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "name TEXT NOT NULL, email TEXT NOT NULL UNIQUE)");
        }
    }

    public List<User> read() throws SQLException {
        List<User> users = new ArrayList<>();
        try (Connection c = DriverManager.getConnection(url);
             PreparedStatement s = c.prepareStatement("SELECT id, name, email FROM users ORDER BY id");
             ResultSet r = s.executeQuery()) {
            while (r.next()) users.add(new User(r.getInt("id"), r.getString("name"), r.getString("email")));
        }
        return users;
    }

    public static String validate(User user) {
        if (user == null) return "пустая запись";
        if (user.name == null || user.name.trim().isEmpty()) return "пустое имя";
        if (user.email == null || user.email.trim().isEmpty()) return "пустой email";
        return "";
    }

    public String add(List<User> users) throws SQLException {
        int added = 0;
        int rejected = 0;
        StringBuilder reasons = new StringBuilder();
        try (Connection c = DriverManager.getConnection(url)) {
            c.setAutoCommit(false);
            try (PreparedStatement s = c.prepareStatement(
                    "INSERT INTO users(name, email) VALUES (?, ?) ON CONFLICT(email) DO NOTHING")) {
                for (int i = 0; i < users.size(); i++) {
                    User user = users.get(i);
                    String reason = validate(user);
                    if (reason.isEmpty()) {
                        s.setString(1, user.name.trim());
                        // Одинаковое представление email обеспечивает сравнение без регистра и пробелов.
                        s.setString(2, user.email.trim().toLowerCase(Locale.ROOT));
                        if (s.executeUpdate() == 1) added++;
                        else reason = "повторный email";
                    }
                    if (!reason.isEmpty()) {
                        rejected++;
                        reasons.append("\nЗапись ").append(i + 1).append(": ").append(reason);
                    }
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
        // Отчёт возвращается только после успешного commit всей группы.
        return "Добавлено: " + added + ", отклонено: " + rejected + reasons;
    }
}
