package bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bank.controller.AccountController;
import bank.controller.ApplicationController;
import bank.controller.LoginController;
import bank.dao.AccountDAO;
import bank.dao.CustomerDAO;
import bank.dao.DataSeeder;
import bank.dao.Database;
import bank.dao.JdbcAccountDAO;
import bank.dao.JdbcCustomerDAO;
import bank.dao.JdbcStaffDAO;
import bank.dao.JdbcTransactionDAO;
import bank.dao.StaffDAO;
import bank.dao.TransactionDAO;
import bank.model.Account;
import bank.model.ChequeAccount;
import bank.model.Customer;
import bank.model.Role;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

// Integration tests: controller -> model -> JDBC DAO -> database, using a temporary in-memory database.
class BankIntegrationTest {

    private static CustomerDAO customerDao;
    private static StaffDAO staffDao;
    private static AccountDAO accountDao;
    private static TransactionDAO transactionDao;

    @BeforeAll
    static void setUp() {
        System.setProperty("bank.db.url", "jdbc:h2:mem:banktest;DB_CLOSE_DELAY=-1");
        Database.createTables();
        customerDao = new JdbcCustomerDAO();
        staffDao = new JdbcStaffDAO();
        accountDao = new JdbcAccountDAO();
        transactionDao = new JdbcTransactionDAO();
        DataSeeder.seedIfEmpty(customerDao, staffDao, accountDao, transactionDao);
    }

    @Test
    void sampleDataIsInTheDatabase() {
        assertEquals(10, customerDao.findAll().size());
        assertEquals(16, accountDao.findAll().size());
        assertTrue(transactionDao.findAll().size() >= 10);   // other tests add transactions
    }

    @Test
    void loginAcceptsValidDetailsAndRejectsInvalidOnes() {
        LoginController login = new LoginController(customerDao, staffDao);
        assertFalse(login.login("kago", "wrong"));
        assertFalse(login.login("ghost", "pass123"));
        assertTrue(login.login("kago", "pass123"));
        assertEquals(Role.CUSTOMER, login.getCurrentRole());
        login.logout();
        assertTrue(login.login("neo", "staff123"));
        assertEquals(Role.STAFF, login.getCurrentRole());
    }

    @Test
    void depositUpdatesTheDatabaseAndRecordsATransaction() {
        LoginController login = new LoginController(customerDao, staffDao);
        assertTrue(login.login("tshepo", "pass123"));
        AccountController controller = new AccountController(accountDao, transactionDao);

        double before = accountDao.findByAccountNumber("S-1004").getBalance();
        int historyBefore = transactionDao.findByAccountNumber("S-1004").size();

        double returned = controller.deposit("S-1004", 250);
        assertEquals(before + 250, returned, 0.001);
        assertEquals(before + 250, accountDao.findByAccountNumber("S-1004").getBalance(), 0.001);
        assertEquals(historyBefore + 1, transactionDao.findByAccountNumber("S-1004").size());
    }

    @Test
    void lockedSavingsAccountRejectsWithdrawalAndKeepsItsBalance() {
        AccountController controller = new AccountController(accountDao, transactionDao);
        double before = accountDao.findByAccountNumber("S-1002").getBalance();
        assertThrows(IllegalStateException.class, () -> controller.withdraw("S-1002", 50));
        assertEquals(before, accountDao.findByAccountNumber("S-1002").getBalance(), 0.001);
    }

    @Test
    void chequeAccountAllowsAnOverdraftUpToItsLimitOnly() {
        AccountController controller = new AccountController(accountDao, transactionDao);
        double newBalance = controller.withdraw("C-3003", 3000);
        assertEquals(-800, newBalance, 0.001);
        assertThrows(IllegalArgumentException.class, () -> controller.withdraw("C-3003", 2000));
        assertEquals(-800, accountDao.findByAccountNumber("C-3003").getBalance(), 0.001);
    }

    @Test
    void companyCustomerCannotOpenAChequeAccount() {
        Customer company = customerDao.findByUsername("acme");
        assertNotNull(company);
        assertThrows(IllegalStateException.class,
                () -> company.addAccount(new ChequeAccount("C-9999", "Gaborone", 0, 500)));
    }

    @Test
    void anApplicationMustBeApprovedBeforeTheAccountCanBeUsed() {
        ApplicationController applications = new ApplicationController(accountDao, customerDao, transactionDao);
        AccountController accounts = new AccountController(accountDao, transactionDao);

        Account application = applications.submitApplication("CU006", "INVESTMENT", "Gaborone", 1000, 0);
        String number = application.getAccountNumber();
        assertEquals("Pending", accountDao.findByAccountNumber(number).getStatus());
        assertThrows(IllegalStateException.class, () -> accounts.deposit(number, 100));
        assertThrows(IllegalStateException.class, () -> accounts.withdraw(number, 100));
        assertEquals(1000, accountDao.findByAccountNumber(number).getBalance(), 0.001);

        applications.approve(number);
        assertEquals("Active", accountDao.findByAccountNumber(number).getStatus());
        assertEquals(1100, accounts.deposit(number, 100), 0.001);
        assertEquals(2, transactionDao.findByAccountNumber(number).size());
    }

    @Test
    void aRejectedApplicationCanBeResubmitted() {
        ApplicationController applications = new ApplicationController(accountDao, customerDao, transactionDao);
        String number = applications.submitApplication("CU006", "SAVINGS", "Gaborone", 200, 6).getAccountNumber();

        applications.reject(number);
        assertEquals("Rejected", accountDao.findByAccountNumber(number).getStatus());
        applications.resubmit(number);
        assertEquals("Pending", accountDao.findByAccountNumber(number).getStatus());
    }

    @Test
    void applicationsFollowTheAccountRules() {
        ApplicationController applications = new ApplicationController(accountDao, customerDao, transactionDao);

        assertThrows(IllegalStateException.class,
                () -> applications.submitApplication("CU002", "CHEQUE", "Gaborone", 0, 0));
        assertEquals("Pending",
                applications.submitApplication("CU001", "CHEQUE", "Gaborone", 0, 0).getStatus());
        assertThrows(IllegalArgumentException.class,
                () -> applications.submitApplication("CU006", "INVESTMENT", "Gaborone", 400, 0));
    }

    @Test
    void interestPaymentUpdatesTheBalanceAndCanOnlyBeMadeOncePerMonth() {
        AccountController accounts = new AccountController(accountDao, transactionDao);
        double before = accountDao.findByAccountNumber("S-1001").getBalance();
        long interestTransactionsBefore = transactionDao.findByAccountNumber("S-1001").stream()
                .filter(transaction -> "INTEREST".equals(transaction.getType()))
                .count();

        assertTrue(accounts.getInterestEligibleAccounts().stream()
                .anyMatch(account -> "S-1001".equals(account.getAccountNumber())));

        double paid = accounts.payInterest("S-1001");
        assertEquals(2.50, paid, 0.001);
        assertEquals(before + paid, accountDao.findByAccountNumber("S-1001").getBalance(), 0.001);
        assertEquals(interestTransactionsBefore + 1,
                transactionDao.findByAccountNumber("S-1001").stream()
                        .filter(transaction -> "INTEREST".equals(transaction.getType()))
                        .count());
        assertFalse(accounts.getInterestEligibleAccounts().stream()
                .anyMatch(account -> "S-1001".equals(account.getAccountNumber())));

        assertThrows(IllegalStateException.class, () -> accounts.payInterest("S-1001"));
        assertThrows(IllegalStateException.class, () -> accounts.payInterest("C-3003"));
        assertEquals(before + paid, accountDao.findByAccountNumber("S-1001").getBalance(), 0.001);
    }
}