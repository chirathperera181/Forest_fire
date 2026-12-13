package com.wildfire.controller;

import com.wildfire.auth.ApiClient;
import com.wildfire.auth.ClientSession;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class MainController {

    private final ClientSession clientSession;
    private final ApiClient apiClient;
    private final ConfigurableApplicationContext applicationContext;

    @FXML private Label welcomeLabel;
    @FXML private Label subtitleLabel;
    @FXML private Label currentUserLabel;
    @FXML private Label currentRoleLabel;
    @FXML private Button logoutButton;

    public MainController(ClientSession clientSession, ApiClient apiClient,
                          ConfigurableApplicationContext applicationContext) {
        this.clientSession = clientSession;
        this.apiClient = apiClient;
        this.applicationContext = applicationContext;
    }

    @FXML
    public void initialize() {
        if (!clientSession.isAuthenticated()) {
            // No valid client session: return to login.
            navigateToLogin();
            return;
        }
        String name = clientSession.getFullName() == null ? "User" : clientSession.getFullName();
        String role = clientSession.getRole() == null ? "UNKNOWN" : clientSession.getRole();
        welcomeLabel.setText("Welcome, " + name);
        subtitleLabel.setText("You are signed in to the Wildfire Forest Fire Reporting and Detection System.");
        currentUserLabel.setText("Signed in as: " + name + " (" + (clientSession.getEmail() == null ? "" : clientSession.getEmail()) + ")");
        currentRoleLabel.setText("Role: " + role);
    }

    @FXML
    public void onLogout(ActionEvent event) {
        logoutButton.setDisable(true);
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                try {
                    apiClient.postNoBody("/api/auth/logout", true);
                } catch (Exception ignored) {
                    // Even if server call fails, clear local session.
                }
                return null;
            }
        };
        task.setOnSucceeded(e -> {
            clientSession.clear();
            navigateToLogin();
        });
        task.setOnFailed(e -> {
            clientSession.clear();
            navigateToLogin();
        });
        Thread t = new Thread(task, "logout-request");
        t.setDaemon(true);
        t.start();
    }

    private void navigateToLogin() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
            loader.setControllerFactory(applicationContext::getBean);
            Parent root = loader.load();
            Stage stage = (Stage) (logoutButton != null && logoutButton.getScene() != null
                    ? logoutButton.getScene().getWindow()
                    : (welcomeLabel != null && welcomeLabel.getScene() != null ? welcomeLabel.getScene().getWindow() : null));
            if (stage == null) return;
            Scene scene = new Scene(root, 1200, 750);
            var css = getClass().getResource("/css/style.css");
            if (css != null) scene.getStylesheets().setAll(css.toExternalForm());
            stage.setScene(scene);
            stage.setTitle("Wildfire Forest Fire Reporting and Detection System - Login");
            stage.show();
        } catch (IOException ex) {
            // If navigation fails, at least clear session.
            clientSession.clear();
        }
    }
}
