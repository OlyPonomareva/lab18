package ru.guu;

import java.io.File;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;

// Контроллер FXML: получает ввод и вызывает команды, SQL здесь нет.
public class MainView {
    @FXML private TextField name;
    @FXML private TextField email;
    @FXML private ListView<User> list;
    @FXML private TextArea message;
    private MainViewModel model;

    public void setModel(MainViewModel model) {
        this.model = model;
        list.setItems(model.users);
        message.textProperty().bind(model.message);
    }

    @FXML
    private void add() {
        int before = model.users.size();
        model.add(name.getText(), email.getText());
        if (model.users.size() > before) {
            name.clear();
            email.clear();
        }
    }

    @FXML
    private void importJson() {
        FileChooser chooser = chooser("Импорт JSON");
        File file = chooser.showOpenDialog(list.getScene().getWindow());
        model.importFile(file);
    }

    @FXML
    private void exportJson() {
        FileChooser chooser = chooser("Экспорт JSON");
        chooser.setInitialFileName("export.json");
        File file = chooser.showSaveDialog(list.getScene().getWindow());
        if (file == null) return;
        if (file.exists()) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Заменить существующий файл?",
                    ButtonType.YES, ButtonType.NO);
            confirm.initOwner(list.getScene().getWindow());
            if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;
        }
        model.exportFile(file);
    }

    private FileChooser chooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON", "*.json"));
        return chooser;
    }
}
