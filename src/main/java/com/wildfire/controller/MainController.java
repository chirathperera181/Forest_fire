package com.wildfire.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import org.springframework.stereotype.Component;


@Component
public class MainController {

    @FXML
    private Label welcomeLabel;

    @FXML
    private Label subtitleLabel;

    @FXML
    public void initialize() {
        // Placeholder: future navigation and data binding will be initialized here.
    }
}
