package bank.view;

import bank.controller.ApplicationController;
import bank.controller.LoginController;
import bank.model.Account;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

// Boundary class: staff home screen where pending account applications are approved or rejected.
public class StaffView {

    private final Label welcomeLabel = new Label();
    private final TableView<Account> applicationsTable = new TableView<>();
    private final Button approveButton = new Button("Approve");
    private final Button rejectButton = new Button("Reject");
    private final Button refreshButton = new Button("Refresh");
    private final Button logoutButton = new Button("Logout");
    private final Label resultLabel = new Label();
    private final VBox root = new VBox(12);
    private final ApplicationController controller;

    public StaffView(LoginController loginController, ApplicationController controller, Runnable onLogout) {
        this.controller = controller;
        welcomeLabel.setText("Welcome, " + loginController.getCurrentStaff().getDisplayName() + " (staff)");
        welcomeLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        TableColumn<Account, String> numberColumn = new TableColumn<>("Account number");
        numberColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getAccountNumber()));
        numberColumn.setPrefWidth(130);

        TableColumn<Account, String> typeColumn = new TableColumn<>("Type");
        typeColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getClass().getSimpleName().replace("Account", "")));
        typeColumn.setPrefWidth(100);

        TableColumn<Account, String> applicantColumn = new TableColumn<>("Applicant");
        applicantColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                controller.getApplicantName(cell.getValue().getAccountNumber())));
        applicantColumn.setPrefWidth(200);

        TableColumn<Account, String> depositColumn = new TableColumn<>("Initial deposit");
        depositColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                String.format("BWP %.2f", cell.getValue().getBalance())));
        depositColumn.setPrefWidth(130);

        applicationsTable.getColumns().add(numberColumn);
        applicationsTable.getColumns().add(typeColumn);
        applicationsTable.getColumns().add(applicantColumn);
        applicationsTable.getColumns().add(depositColumn);
        applicationsTable.setPlaceholder(new Label("No pending applications"));
        VBox.setVgrow(applicationsTable, Priority.ALWAYS);

        approveButton.setOnAction(event -> decide(true));
        rejectButton.setOnAction(event -> decide(false));
        refreshButton.setOnAction(event -> refresh());
        logoutButton.setOnAction(event -> {
            loginController.logout();
            onLogout.run();
        });

        root.setPadding(new Insets(20));
        root.getChildren().addAll(welcomeLabel, new Label("Pending account applications"), applicationsTable,
                new HBox(10, approveButton, rejectButton, refreshButton, logoutButton), resultLabel);
        refresh();
    }

    private void decide(boolean approve) {
        Account selected = applicationsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showResult("Select an application first.", true);
            return;
        }
        try {
            if (approve) {
                controller.approve(selected.getAccountNumber());
                showResult("Approved " + selected.getAccountNumber(), false);
            } else {
                controller.reject(selected.getAccountNumber());
                showResult("Rejected " + selected.getAccountNumber(), false);
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            showResult(e.getMessage(), true);
        }
        refresh();
    }

    private void refresh() {
        applicationsTable.setItems(FXCollections.observableArrayList(controller.getPendingApplications()));
    }

    private void showResult(String message, boolean isError) {
        resultLabel.setStyle(isError ? "-fx-text-fill: #c0392b;" : "-fx-text-fill: #1e8449;");
        resultLabel.setText(message);
    }

    public Parent getRoot() {
        return root;
    }
}