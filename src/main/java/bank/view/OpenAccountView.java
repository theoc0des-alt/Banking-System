package bank.view;

import bank.controller.ApplicationController;
import bank.controller.LoginController;
import bank.model.Account;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

// Boundary class: a customer applies for a new account and can resubmit a rejected application.
public class OpenAccountView {

    private final ComboBox<String> typeChoice = new ComboBox<>();
    private final ComboBox<Integer> lockChoice = new ComboBox<>();
    private final TextField branchField = new TextField("Gaborone");
    private final TextField depositField = new TextField();
    private final Button applyButton = new Button("Apply");
    private final Label resultLabel = new Label();
    private final TableView<Account> applicationsTable = new TableView<>();
    private final Button resubmitButton = new Button("Resubmit selected");
    private final Button backButton = new Button("Back to dashboard");
    private final VBox root = new VBox(12);
    private final ApplicationController controller;
    private final String customerId;

    public OpenAccountView(ApplicationController controller, LoginController loginController, Runnable onBack) {
        this.controller = controller;
        this.customerId = loginController.getCurrentCustomer().getCustomerId();

        Label title = new Label("Open a new account");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        typeChoice.getItems().addAll("Savings", "Investment", "Cheque");
        typeChoice.setPromptText("Account type");
        lockChoice.getItems().addAll(6, 12);
        lockChoice.setPromptText("Lock period (months)");
        branchField.setPromptText("Branch");
        depositField.setPromptText("Initial deposit (BWP)");

        lockChoice.visibleProperty().bind(typeChoice.valueProperty().isEqualTo("Savings"));
        lockChoice.managedProperty().bind(lockChoice.visibleProperty());

        TableColumn<Account, String> numberColumn = new TableColumn<>("Account number");
        numberColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getAccountNumber()));
        numberColumn.setPrefWidth(140);

        TableColumn<Account, String> typeColumn = new TableColumn<>("Type");
        typeColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getClass().getSimpleName().replace("Account", "")));
        typeColumn.setPrefWidth(110);

        TableColumn<Account, String> statusColumn = new TableColumn<>("Status");
        statusColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStatus()));
        statusColumn.setPrefWidth(110);

        applicationsTable.getColumns().add(numberColumn);
        applicationsTable.getColumns().add(typeColumn);
        applicationsTable.getColumns().add(statusColumn);
        applicationsTable.setPlaceholder(new Label("No pending or rejected applications"));
        VBox.setVgrow(applicationsTable, Priority.ALWAYS);

        applyButton.setOnAction(event -> apply());
        resubmitButton.setOnAction(event -> resubmit());
        backButton.setOnAction(event -> onBack.run());

        root.setPadding(new Insets(20));
        root.getChildren().addAll(title, typeChoice, lockChoice, branchField, depositField, applyButton,
                resultLabel, new Label("My applications"), applicationsTable,
                new HBox(10, resubmitButton, backButton));
        refresh();
    }

    private void apply() {
        if (typeChoice.getValue() == null) {
            showResult("Choose an account type.", true);
            return;
        }
        double deposit;
        try {
            deposit = Double.parseDouble(depositField.getText().trim());
        } catch (NumberFormatException e) {
            showResult("Enter a valid initial deposit.", true);
            return;
        }
        int lockMonths = 0;
        if (typeChoice.getValue().equals("Savings")) {
            if (lockChoice.getValue() == null) {
                showResult("Choose a lock period (6 or 12 months).", true);
                return;
            }
            lockMonths = lockChoice.getValue();
        }
        try {
            Account application = controller.submitApplication(customerId, typeChoice.getValue().toUpperCase(),
                    branchField.getText(), deposit, lockMonths);
            showResult("Application " + application.getAccountNumber() + " submitted. Waiting for approval.", false);
            depositField.clear();
        } catch (IllegalArgumentException | IllegalStateException e) {
            showResult(e.getMessage(), true);
        }
        refresh();
    }

    private void resubmit() {
        Account selected = applicationsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showResult("Select a rejected application first.", true);
            return;
        }
        try {
            controller.resubmit(selected.getAccountNumber());
            showResult("Application " + selected.getAccountNumber() + " resubmitted.", false);
        } catch (IllegalArgumentException | IllegalStateException e) {
            showResult(e.getMessage(), true);
        }
        refresh();
    }

    private void refresh() {
        applicationsTable.setItems(FXCollections.observableArrayList(controller.getMyApplications(customerId)));
    }

    private void showResult(String message, boolean isError) {
        resultLabel.setStyle(isError ? "-fx-text-fill: #c0392b;" : "-fx-text-fill: #1e8449;");
        resultLabel.setText(message);
    }

    public Parent getRoot() {
        return root;
    }
}
