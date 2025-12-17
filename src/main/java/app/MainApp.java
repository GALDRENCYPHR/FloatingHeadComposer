package app;

import app.ui.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {
    @Override
    public void start(Stage primaryStage) {
        MainView root = new MainView();
        Scene scene = new Scene(root, 640, 520);
        scene.getStylesheets().add(MainApp.class.getResource("/app/app.css").toExternalForm());

        primaryStage.setTitle("Floating Head Composer");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
