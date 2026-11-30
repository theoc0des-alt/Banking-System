package bank.view;

import bank.controller.LoginController;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

// Boundary class: shows the login screen and collects input. All checking is done by LoginController.
public class LoginView {

    private final TextField usernameField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final Button loginButton = new Button("Login");
    private final Label errorLabel = new Label();
    private final VBox root = new VBox(12);

    public LoginView(LoginController controller, Runnable onLoginSuccess) {
        Label title = new Label("Banking System");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        usernameField.setPromptText("Username");
        passwordField.setPromptText("Password");
        errorLabel.setStyle("-fx-text-fill: #c0392b;");
        loginButton.setDefaultButton(true);
        loginButton.setMaxWidth(Double.MAX_VALUE);

        loginButton.setOnAction(event -> {
            try {
                if (controller.login(usernameField.getText(), passwordField.getText())) {
                    onLoginSuccess.run();
                } else {
                    showError("Invalid username or password. Attempts left: " + controller.getRemainingAttempts());
                }
            } catch (IllegalStateException e) {
                showError(e.getMessage());
            }
        });

        root.setPadding(new Insets(30));
        root.setAlignment(Pos.CENTER);
        root.getChildren().addAll(title, usernameField, passwordField, loginButton, errorLabel);
    }

    public Parent getRoot() {
        return root;
    }

    public void showError(String message) {
        errorLabel.setText(message);
    }
}