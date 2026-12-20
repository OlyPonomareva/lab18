package ru.guu;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.File;
import java.nio.file.*;
import java.sql.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class UserTest {
    @TempDir Path temp;
    String database() { return temp.resolve("users.db").toString(); }
    MainViewModel model() throws Exception { return new MainViewModel(new UserRepository(database())); }
    File json(String text) throws Exception {
        return Files.writeString(temp.resolve("input.json"), text).toFile();
    }

    @Test void validAndEmptyName() throws Exception {
        MainViewModel m = model();
        m.importFile(json("""
                [{"id":88,"name":"Анна","email":"a@x"},{"name":"  ","email":"b@x"}]
                """));
        assertEquals(1, m.users.size());
        assertTrue(m.message.get().contains("Добавлено: 1, отклонено: 1"));
        assertTrue(m.message.get().contains("пустое имя"));
        assertNotEquals(88, m.users.get(0).id);
    }

    @Test void duplicateEmailAndSharedValidation() throws Exception {
        MainViewModel m = model();
        m.add("Анна", "  A@X  ");
        m.importFile(json("[{\"name\":\"Другая\",\"email\":\"a@x\"}]"));
        assertEquals(1, m.users.size());
        assertTrue(m.message.get().contains("Добавлено: 0, отклонено: 1"));
        m.add(" ", "b@x"); assertTrue(m.message.get().contains("пустое имя"));
        m.add("Имя", " "); assertTrue(m.message.get().contains("пустой email"));
        assertEquals(1, model().users.size());
    }

    @Test void malformedJsonWritesNothing() throws Exception {
        MainViewModel m = model();
        for (String bad : List.of("[{\"name\":\"Новый\",\"email\":\"n@x\"},", "[{name:'Новый',email:'n@x'}]", "null", "{}")) {
            m.importFile(json(bad));
            assertTrue(m.users.isEmpty());
            assertTrue(model().users.isEmpty());
            assertTrue(m.message.get().startsWith("Ошибка файла"));
        }
    }

    @Test void cancelledChoiceChangesNothing() throws Exception {
        MainViewModel m = model(); m.add("Анна", "a@x");
        String message = m.message.get();
        m.importFile(null); m.exportFile(null);
        assertEquals(message, m.message.get());
        assertEquals(1, m.users.size());
    }

    @Test void databaseFailureRollsBackGroup() throws Exception {
        MainViewModel m = model();
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + database()); Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TRIGGER stop_insert BEFORE INSERT ON users WHEN NEW.name = 'Ошибка' "
                    + "BEGIN SELECT RAISE(ABORT, 'Проверка отката'); END");
        }
        m.importFile(json("[{\"name\":\"Первая\",\"email\":\"a@x\"},{\"name\":\"Ошибка\",\"email\":\"b@x\"}]"));
        assertTrue(model().users.isEmpty());
        assertTrue(m.message.get().startsWith("Ошибка базы"));
    }

    @Test void exportAndImportAgain() throws Exception {
        MainViewModel m = model(); m.add("Анна", "a@x"); m.add("Борис", "b@x");
        File output = temp.resolve("export.json").toFile();
        m.exportFile(output);
        assertTrue(Files.readString(output.toPath()).contains("Анна"));
        MainViewModel other = new MainViewModel(new UserRepository(temp.resolve("other.db").toString()));
        other.importFile(output);
        assertEquals(2, other.users.size());
        other.importFile(output);
        assertEquals(2, other.users.size());
        assertTrue(other.message.get().contains("Добавлено: 0, отклонено: 2"));
    }

    @Test void duplicatesWithinFileAndNullEntry() throws Exception {
        MainViewModel m = model();
        m.importFile(json("[{\"id\":7,\"name\":\"А\",\"email\":\"A@X\"},{\"id\":7,\"name\":\"Б\",\"email\":\" a@x \"},null]"));
        assertEquals(1, m.users.size());
        assertTrue(m.message.get().contains("Добавлено: 1, отклонено: 2"));
    }
    @Test void readFailureDoesNotClaimRollbackAfterCommit() throws Exception {
        UserRepository repository = new UserRepository(database()) {
            private int reads;
            @Override
            public List<User> read() throws SQLException {
                if (++reads > 1) throw new SQLException("Ошибка чтения");
                return super.read();
            }
        };
        MainViewModel m = new MainViewModel(repository);
        m.add("Анна", "a@x");
        assertEquals(1, new UserRepository(database()).read().size());
        assertTrue(m.message.get().contains("Добавлено: 1"));
        assertTrue(m.message.get().contains("Данные сохранены, но список не обновлён"));
        assertFalse(m.message.get().contains("Данные не импортированы"));
    }
}
