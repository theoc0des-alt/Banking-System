package bank.view;

import bank.controller.AccountController;
import bank.controller.LoginController;
import bank.dao.*;
import bank.model.Role;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

// Starts the application: sets up the database, builds the controllers and shows the first screen.
public class BankApp extends Application {

    private Stage stage;
    private LoginController loginController;
    private AccountController accountController;

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;

        Database.createTables();
        CustomerDAO customerDao = new JdbcCustomerDAO();
        StaffDAO staffDao = new JdbcStaffDAO();
        AccountDAO accountDao = new JdbcAccountDAO();
        TransactionDAO transactionDao = new JdbcTransactionDAO();
        DataSeeder.seedIfEmpty(customerDao, staffDao, accountDao, transactionDao);

        loginController = new LoginController(customerDao, staffDao);
        accountController = new AccountController(accountDao, transactionDao);

        stage.setTitle("Banking System");
        showLogin();
        stage.show();
    }

    private void showLogin() {
        show(new LoginView(loginController, this::showHome).getRoot(), 400, 340);
    }

    private void showHome() {
        if (loginController.getCurrentRole() == Role.CUSTOMER) {
            showDashboard();
        } else {
            show(new StaffView(loginController, this::showLogin).getRoot(), 560, 300);
        }
    }

    private void showDashboard() {
        show(new DashboardView(accountController, loginController, this::showAccountView, this::showLogin).getRoot(),
                760, 450);
    }

    private void showAccountView() {
        show(new AccountView(accountController, loginController, this::showDashboard).getRoot(), 640, 560);
    }

    private void show(Parent root, double width, double height) {
        stage.setScene(new Scene(root, width, height));
        stage.centerOnScreen();
    }

    public static void main(String[] args) {
        launch(args);
    }
}