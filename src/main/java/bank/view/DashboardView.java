package bank.view;

import bank.controller.AccountController;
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

// Boundary class: the customer dashboard. It only displays what AccountController returns.
public class DashboardView {

    private final TableView<Account> accountsTable = new TableView<>();
    private final Label welcomeLabel = new Label();
    private final Button manageButton = new Button("Deposit / Withdraw / History");
    private final Button openButton = new Button("Open an account");
    private final Button refreshButton = new Button("Refresh");
    private final Button logoutButton = new Button("Logout");
    private final VBox root = new VBox(12);
    private final AccountController accountController;
    private final String customerId;

    public DashboardView(AccountController accountController, LoginController loginController,
                         Runnable onManageAccounts, Runnable onOpenAccount, Runnable onLogout) {
        this.accountController = accountController;
        this.customerId = loginController.getCurrentCustomer().getCustomerId();

        welcomeLabel.setText("Welcome, " + loginController.getCurrentCustomer().getDisplayName());
        welcomeLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        TableColumn<Account, String> numberColumn = new TableColumn<>("Account number");
        numberColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getAccountNumber()));
        numberColumn.setPrefWidth(140);

        TableColumn<Account, String> typeColumn = new TableColumn<>("Type");
        typeColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getClass().getSimpleName().replace("Account", "")));
        typeColumn.setPrefWidth(110);

        TableColumn<Account, String> branchColumn = new TableColumn<>("Branch");
        branchColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getBranch()));
        branchColumn.setPrefWidth(120);

        TableColumn<Account, String> balanceColumn = new TableColumn<>("Balance");
        balanceColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                String.format("BWP %.2f", cell.getValue().getBalance())));
        balanceColumn.setPrefWidth(130);

        TableColumn<Account, String> statusColumn = new TableColumn<>("Status");
        statusColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStatus()));
        statusColumn.setPrefWidth(90);

        accountsTable.getColumns().add(numberColumn);
        accountsTable.getColumns().add(typeColumn);
        accountsTable.getColumns().add(branchColumn);
        accountsTable.getColumns().add(balanceColumn);
        accountsTable.getColumns().add(statusColumn);
        VBox.setVgrow(accountsTable, Priority.ALWAYS);

        manageButton.setOnAction(event -> onManageAccounts.run());
        openButton.setOnAction(event -> onOpenAccount.run());
        refreshButton.setOnAction(event -> loadAccounts());
        logoutButton.setOnAction(event -> {
            loginController.logout();
            onLogout.run();
        });

        root.setPadding(new Insets(20));
        root.getChildren().addAll(welcomeLabel, accountsTable,
                new HBox(10, manageButton, openButton, refreshButton, logoutButton));
        loadAccounts();
    }

    private void loadAccounts() {
        accountsTable.setItems(FXCollections.observableArrayList(accountController.getAccounts(customerId)));
    }

    public Parent getRoot() {
        return root;
    }
}