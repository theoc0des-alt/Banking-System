package bank.view;

import bank.controller.AccountController;
import bank.controller.ApplicationController;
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
    private ApplicationController applicationController;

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
        applicationController = new ApplicationController(accountDao, customerDao, transactionDao);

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
            show(new StaffView(loginController, applicationController, accountController, this::showLogin)
                    .getRoot(), 800, 520);
        }
    }

    private void showDashboard() {
        show(new DashboardView(accountController, loginController, this::showAccountView,
                this::showOpenAccountView, this::showLogin).getRoot(), 860, 450);
    }

    private void showAccountView() {
        show(new AccountView(accountController, loginController, this::showDashboard).getRoot(), 640, 560);
    }

    private void showOpenAccountView() {
        show(new OpenAccountView(applicationController, loginController, this::showDashboard).getRoot(), 560, 640);
    }

    private void show(Parent root, double width, double height) {
        stage.setScene(new Scene(root, width, height));
        stage.centerOnScreen();
    }

    public static void main(String[] args) {
        launch(args);
    }
}