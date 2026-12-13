package com.wildfire.controller;

import com.wildfire.auth.ApiClient;
import com.wildfire.auth.ClientSession;
import com.wildfire.auth.LoginRequest;
import com.wildfire.auth.LoginResponse;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class LoginController {

    private final ApiClient apiClient;
    private final ClientSession clientSession;
    private final ConfigurableApplicationContext applicationContext;

    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginButton;
    @FXML private Label errorLabel;
    @FXML private ProgressIndicator loadingIndicator;

    public LoginController(ApiClient apiClient, ClientSession clientSession,
                           ConfigurableApplicationContext applicationContext) {
        this.apiClient = apiClient;
        this.clientSession = clientSession;
        this.applicationContext = applicationContext;
    }

    @FXML
    public void initialize() {
        showError(null);
        setLoading(false);
    }

    @FXML
    public void onLogin(ActionEvent event) {
        String email = emailField.getText() == null ? "" : emailField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();

        if (email.isBlank() || password.isBlank()) {
            showError("Please enter both email and password.");
            return;
        }
        // basic email shape check; server performs full validation.
        if (!email.contains("@")) {
            showError("Please enter a valid email address.");
            return;
        }

        setLoading(true);
        showError(null);

        Task<ApiClient.ApiResponse> task = new Task<>() {
            @Override
            protected ApiClient.ApiResponse call() throws Exception {
                return apiClient.postJson("/api/auth/login", new LoginRequest(email, password), false);
            }
        };

        task.setOnSucceeded(e -> {
            setLoading(false);
            ApiClient.ApiResponse response = task.getValue();
            handleLoginResponse(response);
        });

        task.setOnFailed(e -> {
            setLoading(false);
            showError("Unable to connect to the server. Please ensure the application backend is running.");
        });

        Thread t = new Thread(task, "login-request");
        t.setDaemon(true);
        t.start();
    }

    private void handleLoginResponse(ApiClient.ApiResponse response) {
        try {
            if (response.is2xx()) {
                LoginResponse login = apiClient.readValue(response.body(), LoginResponse.class);
                clientSession.setSession(
                        login.getAccessToken(),
                        login.getUserId(),
                        login.getFullName(),
                        login.getEmail(),
                        login.getRole() == null ? null : login.getRole().name()
                );
                navigateToMain();
                return;
            }

            String message = apiClient.extractMessage(response.body());
            if (response.statusCode() == 401) {
                showError("Invalid email or password.");
            } else if (response.statusCode() == 403) {
                // Server provides safe account-status message.
                showError(message);
            } else if (response.statusCode() == 400) {
                showError(message);
            } else {
                showError("Login failed. Please try again.");
            }
        } catch (Exception ex) {
            showError("Login failed due to an unexpected response. Please try again.");
        } finally {
            passwordField.clear();
        }
    }

    private void navigateToMain() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main.fxml"));
            loader.setControllerFactory(applicationContext::getBean);
            Parent root = loader.load();
            Stage stage = (Stage) loginButton.getScene().getWindow();
            Scene scene = new Scene(root, 1200, 750);
            var css = getClass().getResource("/css/style.css");
            if (css != null) {
                scene.getStylesheets().setAll(css.toExternalForm());
            }
            stage.setScene(scene);
            stage.setTitle("Wildfire Forest Fire Reporting and Detection System");
            stage.show();
        } catch (IOException ex) {
            clientSession.clear();
            showError("Unable to open the main screen. Please try again.");
        }
    }

    private void setLoading(boolean loading) {
        loginButton.setDisable(loading);
        emailField.setDisable(loading);
        passwordField.setDisable(loading);
        loadingIndicator.setVisible(loading);
        loadingIndicator.setManaged(loading);
    }

    private void showError(String message) {
        if (message == null || message.isBlank()) {
            errorLabel.setText("");
            errorLabel.setVisible(false);
            errorLabel.setManaged(false);
        } else {
            errorLabel.setText(message);
            errorLabel.setVisible(true);
            errorLabel.setManaged(true);
        }
    }
}
