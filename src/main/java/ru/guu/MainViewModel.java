package ru.guu;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class MainViewModel {
    private final UserRepository repository;
    private final Gson gson = new GsonBuilder().setStrictness(Strictness.STRICT).setPrettyPrinting().create();
    public final ObservableList<User> users = FXCollections.observableArrayList();
    public final StringProperty message = new SimpleStringProperty("");

    public MainViewModel(UserRepository repository) throws SQLException {
        this.repository = repository;
        reload();
    }

    private void reload() throws SQLException {
        users.setAll(repository.read());
    }

    public boolean add(String name, String email) {
        return save(List.of(new User(0, name, email)));
    }

    private boolean save(List<User> input) {
        String result;
        try {
            result = repository.add(input);
        } catch (SQLException e) {
            message.set("Ошибка базы. Данные не импортированы: " + e.getMessage());
            return false;
        }
        try {
            reload();
            message.set(result);
        } catch (SQLException e) {
            // Вставки уже подтверждены. Ошибка чтения не отменяет сохранение.
            message.set(result + "\nДанные сохранены, но список не обновлён: " + e.getMessage());
        }
        return true;
    }

    public void importFile(File file) {
        if (file == null) return; // Отмена не меняет ни данные, ни предыдущее сообщение.
        try {
            String text = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            // Файл уже прочитан целиком. Ошибка разбора не даёт начать вставки.
            User[] input = gson.fromJson(text, User[].class);
            if (input == null) throw new IllegalArgumentException("Ожидается массив пользователей");
            save(Arrays.asList(input));
        } catch (IOException | RuntimeException e) {
            message.set("Ошибка файла. Импорт отменён: " + e.getMessage());
        }
    }

    public void exportFile(File file) {
        if (file == null) return;
        try {
            List<User> saved = repository.read();
            try (Writer writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
                gson.toJson(saved, writer);
            }
            message.set("Экспортировано записей: " + saved.size());
        } catch (IOException | SQLException | RuntimeException e) {
            message.set("Ошибка экспорта: " + e.getMessage());
        }
    }
}
