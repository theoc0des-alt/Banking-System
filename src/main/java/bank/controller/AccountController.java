package bank.controller;

import bank.dao.AccountDAO;
import bank.dao.TransactionDAO;
import bank.model.Account;
import bank.model.InterestBearing;
import bank.model.Transaction;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AccountController {

    private final AccountDAO accountDAO;
    private final TransactionDAO transactionDAO;

    public AccountController(AccountDAO accountDAO, TransactionDAO transactionDAO) {
        this.accountDAO = accountDAO;
        this.transactionDAO = transactionDAO;
    }

    public double deposit(String accountNumber, double amount) {
        checkAmount(amount);
        Account account = find(accountNumber);
        requireActive(account);
        account.deposit(amount);
        accountDAO.update(account);
        transactionDAO.save(new Transaction(newId(), "DEPOSIT", amount, accountNumber));
        return account.getBalance();
    }

    public double withdraw(String accountNumber, double amount) {
        checkAmount(amount);
        Account account = find(accountNumber);
        requireActive(account);
        account.withdraw(amount);              // each account type enforces its own rules
        accountDAO.update(account);
        transactionDAO.save(new Transaction(newId(), "WITHDRAWAL", amount, accountNumber));
        return account.getBalance();
    }

    public List<Account> getInterestEligibleAccounts() {
        List<Account> eligible = new ArrayList<>();
        YearMonth currentMonth = YearMonth.now();
        for (Account account : accountDAO.findAll()) {
            if ("Active".equals(account.getStatus())
                    && account instanceof InterestBearing interestBearing
                    && interestBearing.calculateInterest() > 0
                    && !hasInterestBeenPaidThisMonth(account.getAccountNumber(), currentMonth)) {
                eligible.add(account);
            }
        }
        return eligible;
    }

    public double payInterest(String accountNumber) {
        Account account = find(accountNumber);
        requireActive(account);
        if (!(account instanceof InterestBearing interestBearing)) {
            throw new IllegalStateException("This account does not earn interest");
        }
        if (hasInterestBeenPaidThisMonth(accountNumber, YearMonth.now())) {
            throw new IllegalStateException("Interest has already been paid for this account this month");
        }

        double interest = interestBearing.calculateInterest();
        if (interest <= 0) {
            throw new IllegalStateException("No interest is due on this account");
        }
        interestBearing.payInterest();
        accountDAO.update(account);
        transactionDAO.save(new Transaction(newId(), "INTEREST", interest, accountNumber));
        return interest;
    }

    public List<Account> getAccounts(String customerId) {
        return accountDAO.findByCustomerId(customerId);
    }

    public double getBalance(String accountNumber) {
        return find(accountNumber).getBalance();
    }

    public List<Transaction> getHistory(String accountNumber) {
        return transactionDAO.findByAccountNumber(accountNumber);
    }

    private void requireActive(Account account) {
        if (!"Active".equals(account.getStatus())) {
            throw new IllegalStateException("This account is not active yet (status: " + account.getStatus() + ")");
        }
    }

    private boolean hasInterestBeenPaidThisMonth(String accountNumber, YearMonth month) {
        for (Transaction transaction : transactionDAO.findByAccountNumber(accountNumber)) {
            if ("INTEREST".equals(transaction.getType())
                    && YearMonth.from(transaction.getDate()).equals(month)) {
                return true;
            }
        }
        return false;
    }

    private void checkAmount(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Enter a valid amount");
        }
    }

    private Account find(String accountNumber) {
        Account account = accountDAO.findByAccountNumber(accountNumber);
        if (account == null) {
            throw new IllegalArgumentException("Account not found");
        }
        return account;
    }

    private String newId() {
        return "T" + UUID.randomUUID().toString().substring(0, 8);
    }
}