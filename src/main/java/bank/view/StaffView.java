package bank.view;

import bank.controller.LoginController;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

// Boundary class: temporary staff home screen. Approval, search and interest screens are added later.
public class StaffView {

    private final Label welcomeLabel = new Label();
    private final Label noteLabel = new Label("Staff tools (approve accounts, search, pay interest) are coming next.");
    private final Button logoutButton = new Button("Logout");
    private final VBox root = new VBox(14);

    public StaffView(LoginController loginController, Runnable onLogout) {
        welcomeLabel.setText("Welcome, " + loginController.getCurrentStaff().getDisplayName() + " (staff)");
        welcomeLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        logoutButton.setOnAction(event -> {
            loginController.logout();
            onLogout.run();
        });

        root.setPadding(new Insets(30));
        root.setAlignment(Pos.CENTER);
        root.getChildren().addAll(welcomeLabel, noteLabel, logoutButton);
    }

    public Parent getRoot() {
        return root;
    }
}