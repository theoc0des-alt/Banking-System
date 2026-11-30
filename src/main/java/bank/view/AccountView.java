package bank.view;

import bank.controller.AccountController;
import bank.controller.LoginController;
import bank.model.Account;
import bank.model.Transaction;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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

// Boundary class: deposit, withdraw and transaction history for one account.
// It only collects input and shows results. The rules live in AccountController and the model.
public class AccountView {

    private final ComboBox<String> accountChoice = new ComboBox<>();
    private final TextField amountField = new TextField();
    private final Button depositButton = new Button("Deposit");
    private final Button withdrawButton = new Button("Withdraw");
    private final Label balanceLabel = new Label();
    private final Label resultLabel = new Label();
    private final TableView<Transaction> historyTable = new TableView<>();
    private final Button backButton = new Button("Back to dashboard");
    private final VBox root = new VBox(12);
    private final AccountController controller;

    public AccountView(AccountController controller, LoginController loginController, Runnable onBack) {
        this.controller = controller;
        String customerId = loginController.getCurrentCustomer().getCustomerId();

        Label title = new Label("Deposit, withdraw and history");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        accountChoice.setPromptText("Choose an account");
        amountField.setPromptText("Amount (BWP)");
        balanceLabel.setStyle("-fx-font-weight: bold;");

        TableColumn<Transaction, String> dateColumn = new TableColumn<>("Date");
        dateColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDate().toString()));
        dateColumn.setPrefWidth(110);

        TableColumn<Transaction, String> timeColumn = new TableColumn<>("Time");
        timeColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getTime().withNano(0).toString()));
        timeColumn.setPrefWidth(90);

        TableColumn<Transaction, String> typeColumn = new TableColumn<>("Type");
        typeColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getType()));
        typeColumn.setPrefWidth(120);

        TableColumn<Transaction, String> amountColumn = new TableColumn<>("Amount");
        amountColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                String.format("BWP %.2f", cell.getValue().getAmount())));
        amountColumn.setPrefWidth(130);

        historyTable.getColumns().add(dateColumn);
        historyTable.getColumns().add(timeColumn);
        historyTable.getColumns().add(typeColumn);
        historyTable.getColumns().add(amountColumn);
        VBox.setVgrow(historyTable, Priority.ALWAYS);

        for (Account account : controller.getAccounts(customerId)) {
            accountChoice.getItems().add(account.getAccountNumber());
        }
        accountChoice.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> refresh());

        depositButton.setOnAction(event -> submit(true));
        withdrawButton.setOnAction(event -> submit(false));
        backButton.setOnAction(event -> onBack.run());

        root.setPadding(new Insets(20));
        root.getChildren().addAll(title, accountChoice, balanceLabel,
                new HBox(10, amountField, depositButton, withdrawButton),
                resultLabel, historyTable, backButton);

        if (!accountChoice.getItems().isEmpty()) {
            accountChoice.getSelectionModel().selectFirst();
        }
    }

    private void submit(boolean isDeposit) {
        String accountNumber = accountChoice.getValue();
        if (accountNumber == null) {
            showResult("Choose an account first.", true);
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(amountField.getText().trim());
        } catch (NumberFormatException e) {
            showResult("Enter a valid amount.", true);
            return;
        }
        try {
            double newBalance = isDeposit
                    ? controller.deposit(accountNumber, amount)
                    : controller.withdraw(accountNumber, amount);
            showResult(String.format("%s BWP %.2f. New balance: BWP %.2f",
                    isDeposit ? "Deposited" : "Withdrew", amount, newBalance), false);
            amountField.clear();
        } catch (IllegalArgumentException | IllegalStateException e) {
            showResult(e.getMessage(), true);
        }
        refresh();
    }

    private void refresh() {
        String accountNumber = accountChoice.getValue();
        if (accountNumber == null) {
            balanceLabel.setText("");
            historyTable.getItems().clear();
            return;
        }
        balanceLabel.setText(String.format("Balance: BWP %.2f", controller.getBalance(accountNumber)));
        List<Transaction> history = new ArrayList<>(controller.getHistory(accountNumber));
        Collections.reverse(history);   // newest first
        historyTable.setItems(FXCollections.observableArrayList(history));
    }

    private void showResult(String message, boolean isError) {
        resultLabel.setStyle(isError ? "-fx-text-fill: #c0392b;" : "-fx-text-fill: #1e8449;");
        resultLabel.setText(message);
    }

    public Parent getRoot() {
        return root;
    }
}