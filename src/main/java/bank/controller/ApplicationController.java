package bank.controller;

import bank.dao.AccountDAO;
import bank.dao.CustomerDAO;
import bank.dao.TransactionDAO;
import bank.model.Account;
import bank.model.ChequeAccount;
import bank.model.Customer;
import bank.model.InvestmentAccount;
import bank.model.SavingsAccount;
import bank.model.Transaction;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Handles opening accounts: a customer applies, staff approve or reject, and rejected applications can be resubmitted.
public class ApplicationController {

    public static final String PENDING = "Pending";
    public static final String ACTIVE = "Active";
    public static final String REJECTED = "Rejected";

    private static final double DEFAULT_OVERDRAFT_LIMIT = 500.00;

    private final AccountDAO accountDAO;
    private final CustomerDAO customerDAO;
    private final TransactionDAO transactionDAO;

    public ApplicationController(AccountDAO accountDAO, CustomerDAO customerDAO, TransactionDAO transactionDAO) {
        this.accountDAO = accountDAO;
        this.customerDAO = customerDAO;
        this.transactionDAO = transactionDAO;
    }

    // accountType is SAVINGS, INVESTMENT or CHEQUE. lockPeriodMonths is only used for SAVINGS (6 or 12).
    public Account submitApplication(String customerId, String accountType, String branch,
                                     double initialDeposit, int lockPeriodMonths) {
        Customer customer = customerDAO.findById(customerId);
        if (customer == null) {
            throw new IllegalArgumentException("Customer not found");
        }
        if (initialDeposit < 0) {
            throw new IllegalArgumentException("The initial deposit cannot be negative");
        }
        if (branch == null || branch.isBlank()) {
            throw new IllegalArgumentException("Enter a branch");
        }

        Account account;
        switch (accountType) {
            case "SAVINGS" -> account = new SavingsAccount(nextNumber("S-"), branch, initialDeposit, lockPeriodMonths);
            case "INVESTMENT" -> account = new InvestmentAccount(nextNumber("I-"), branch, initialDeposit);
            case "CHEQUE" -> {
                if (!customer.canOpenChequeAccount()) {
                    throw new IllegalStateException("Only employed individual customers can open a Cheque account");
                }
                account = new ChequeAccount(nextNumber("C-"), branch, initialDeposit, DEFAULT_OVERDRAFT_LIMIT);
            }
            default -> throw new IllegalArgumentException("Unknown account type: " + accountType);
        }
        account.setStatus(PENDING);
        accountDAO.save(account, customerId);
        return account;
    }

    public List<Account> getPendingApplications() {
        List<Account> pending = new ArrayList<>();
        for (Account account : accountDAO.findAll()) {
            if (PENDING.equals(account.getStatus())) {
                pending.add(account);
            }
        }
        return pending;
    }

    public List<Account> getMyApplications(String customerId) {
        List<Account> applications = new ArrayList<>();
        for (Account account : accountDAO.findByCustomerId(customerId)) {
            if (!ACTIVE.equals(account.getStatus())) {
                applications.add(account);
            }
        }
        return applications;
    }

    public void approve(String accountNumber) {
        Account account = find(accountNumber);
        if (!PENDING.equals(account.getStatus())) {
            throw new IllegalStateException("Only pending applications can be approved");
        }
        account.setStatus(ACTIVE);
        accountDAO.update(account);
        if (account.getBalance() > 0) {
            transactionDAO.save(new Transaction(newId(), "DEPOSIT", account.getBalance(), accountNumber));
        }
    }

    public void reject(String accountNumber) {
        Account account = find(accountNumber);
        if (!PENDING.equals(account.getStatus())) {
            throw new IllegalStateException("Only pending applications can be rejected");
        }
        account.setStatus(REJECTED);
        accountDAO.update(account);
    }

    public void resubmit(String accountNumber) {
        Account account = find(accountNumber);
        if (!REJECTED.equals(account.getStatus())) {
            throw new IllegalStateException("Only rejected applications can be resubmitted");
        }
        account.setStatus(PENDING);
        accountDAO.update(account);
    }

    public String getApplicantName(String accountNumber) {
        String customerId = accountDAO.findCustomerId(accountNumber);
        Customer customer = customerId == null ? null : customerDAO.findById(customerId);
        return customer == null ? "Unknown" : customer.getDisplayName();
    }

    private Account find(String accountNumber) {
        Account account = accountDAO.findByAccountNumber(accountNumber);
        if (account == null) {
            throw new IllegalArgumentException("Account not found");
        }
        return account;
    }

    private String nextNumber(String prefix) {
        // Start above the seeded sample account numbers.
        int highest = 4999;
        for (Account account : accountDAO.findAll()) {
            String number = account.getAccountNumber();
            if (number.startsWith(prefix)) {
                try {
                    highest = Math.max(highest, Integer.parseInt(number.substring(prefix.length())));
                } catch (NumberFormatException ignored) {
                    // Skip account numbers that do not use the generated numeric suffix.
                }
            }
        }
        return prefix + (highest + 1);
    }

    private String newId() {
        return "T" + UUID.randomUUID().toString().substring(0, 8);
    }
}
