package com.forestfire.forestfire_app;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class JavaFxApplication extends Application {
    @Override
    public void start(Stage stage) {
        stage.setScene(new Scene(new StackPane(new Label("JavaFX + Spring Boot OK")), 400, 200));
        stage.setTitle("JavaFX Test");
        stage.show();
    }
}