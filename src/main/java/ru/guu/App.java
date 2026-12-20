package ru.guu;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

public class App extends Application {
    @Override
    public void start(Stage stage) {
        try {
            String file = getParameters().getNamed().getOrDefault("db", "users.db");
            MainViewModel model = new MainViewModel(new UserRepository(file));
            FXMLLoader loader = new FXMLLoader(App.class.getResource("MainView.fxml"));
            Scene scene = new Scene(loader.load(), 660, 480);
            MainView view = loader.getController();
            view.setModel(model);
            stage.setTitle("ЛЗ18 — Пономарева Ольга");
            stage.setScene(scene);
            stage.show();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Ошибка запуска: " + e.getMessage()).showAndWait();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
