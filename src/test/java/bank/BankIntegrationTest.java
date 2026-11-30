package bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bank.controller.AccountController;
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
        assertTrue(login.login("tshepo", "pass123"));                       // step 1: login
        AccountController controller = new AccountController(accountDao, transactionDao);

        double before = accountDao.findByAccountNumber("S-1004").getBalance();
        int historyBefore = transactionDao.findByAccountNumber("S-1004").size();

        double returned = controller.deposit("S-1004", 250);                // step 2: controller -> model
        assertEquals(before + 250, returned, 0.001);
        assertEquals(before + 250, accountDao.findByAccountNumber("S-1004").getBalance(), 0.001);   // step 3: database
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
        double newBalance = controller.withdraw("C-3003", 3000);            // balance 2200, overdraft limit 2000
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
}