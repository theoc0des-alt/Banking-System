package bank.view;

import bank.controller.AccountController;
import bank.controller.ApplicationController;
import bank.controller.LoginController;
import bank.model.Account;
import bank.model.InterestBearing;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

// Boundary class: staff home screen for application review and interest payments.
public class StaffView {

    private final Label welcomeLabel = new Label();
    private final TableView<Account> applicationsTable = new TableView<>();
    private final Button approveButton = new Button("Approve");
    private final Button rejectButton = new Button("Reject");
    private final Button refreshButton = new Button("Refresh");
    private final TableView<Account> interestAccountsTable = new TableView<>();
    private final Button payInterestButton = new Button("Pay interest");
    private final Button refreshInterestButton = new Button("Refresh");
    private final Button logoutButton = new Button("Logout");
    private final Label resultLabel = new Label();
    private final Label interestResultLabel = new Label();
    private final VBox root = new VBox(12);
    private final ApplicationController controller;
    private final AccountController accountController;

    public StaffView(LoginController loginController, ApplicationController controller,
                     AccountController accountController, Runnable onLogout) {
        this.controller = controller;
        this.accountController = accountController;
        welcomeLabel.setText("Welcome, " + loginController.getCurrentStaff().getDisplayName() + " (staff)");
        welcomeLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        approveButton.setOnAction(event -> decide(true));
        rejectButton.setOnAction(event -> decide(false));
        refreshButton.setOnAction(event -> refresh());
        logoutButton.setOnAction(event -> {
            loginController.logout();
            onLogout.run();
        });
        payInterestButton.setOnAction(event -> payInterest());
        payInterestButton.disableProperty().bind(
                interestAccountsTable.getSelectionModel().selectedItemProperty().isNull());
        refreshInterestButton.setOnAction(event -> refreshInterestAccounts());

        root.setPadding(new Insets(20));
        HBox header = new HBox(12, welcomeLabel, logoutButton);
        HBox.setHgrow(welcomeLabel, Priority.ALWAYS);
        TabPane tabs = new TabPane(createApplicationsTab(), createInterestTab());
        VBox.setVgrow(tabs, Priority.ALWAYS);
        root.getChildren().addAll(header, tabs);
    }

    private Tab createApplicationsTab() {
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

        VBox content = new VBox(12, new Label("Pending account applications"), applicationsTable,
                new HBox(10, approveButton, rejectButton, refreshButton), resultLabel);
        content.setPadding(new Insets(12));
        refresh();

        Tab tab = new Tab("Applications", content);
        tab.setClosable(false);
        return tab;
    }

    private Tab createInterestTab() {
        TableColumn<Account, String> numberColumn = new TableColumn<>("Account number");
        numberColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getAccountNumber()));
        numberColumn.setPrefWidth(140);

        TableColumn<Account, String> typeColumn = new TableColumn<>("Type");
        typeColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getClass().getSimpleName().replace("Account", "")));
        typeColumn.setPrefWidth(120);

        TableColumn<Account, String> balanceColumn = new TableColumn<>("Balance");
        balanceColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                String.format("BWP %.2f", cell.getValue().getBalance())));
        balanceColumn.setPrefWidth(140);

        TableColumn<Account, String> interestColumn = new TableColumn<>("Interest due");
        interestColumn.setCellValueFactory(cell -> new SimpleStringProperty(formatInterestDue(cell.getValue())));
        interestColumn.setPrefWidth(140);

        interestAccountsTable.getColumns().add(numberColumn);
        interestAccountsTable.getColumns().add(typeColumn);
        interestAccountsTable.getColumns().add(balanceColumn);
        interestAccountsTable.getColumns().add(interestColumn);
        interestAccountsTable.setPlaceholder(new Label("No active interest-bearing accounts are due this month"));
        VBox.setVgrow(interestAccountsTable, Priority.ALWAYS);

        Label explanation = new Label(
                "Interest is calculated from the current balance and can be paid once per calendar month.");
        VBox content = new VBox(12, explanation, interestAccountsTable,
                new HBox(10, payInterestButton, refreshInterestButton), interestResultLabel);
        content.setPadding(new Insets(12));
        refreshInterestAccounts();

        Tab tab = new Tab("Interest", content);
        tab.setClosable(false);
        return tab;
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

    private void payInterest() {
        Account selected = interestAccountsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showInterestResult("Select an account first.", true);
            return;
        }
        try {
            double amount = accountController.payInterest(selected.getAccountNumber());
            showInterestResult(String.format("Paid BWP %.2f interest to %s.",
                    amount, selected.getAccountNumber()), false);
        } catch (IllegalArgumentException | IllegalStateException e) {
            showInterestResult(e.getMessage(), true);
        }
        refreshInterestAccounts();
    }

    private void refresh() {
        applicationsTable.setItems(FXCollections.observableArrayList(controller.getPendingApplications()));
    }

    private void refreshInterestAccounts() {
        interestAccountsTable.setItems(
                FXCollections.observableArrayList(accountController.getInterestEligibleAccounts()));
    }

    private String formatInterestDue(Account account) {
        if (!(account instanceof InterestBearing interestBearing)) {
            throw new IllegalStateException("Account does not support interest");
        }
        return String.format("BWP %.2f", interestBearing.calculateInterest());
    }

    private void showResult(String message, boolean isError) {
        resultLabel.setStyle(isError ? "-fx-text-fill: #c0392b;" : "-fx-text-fill: #1e8449;");
        resultLabel.setText(message);
    }

    private void showInterestResult(String message, boolean isError) {
        interestResultLabel.setStyle(isError ? "-fx-text-fill: #c0392b;" : "-fx-text-fill: #1e8449;");
        interestResultLabel.setText(message);
    }

    public Parent getRoot() {
        return root;
    }
}