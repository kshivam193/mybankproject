package com.userfront.service.UserServiceImpl;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.Date;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.userfront.dao.TransactionDao;
import com.userfront.domain.PrimaryAccount;
import com.userfront.domain.PrimaryTransaction;
import com.userfront.domain.Recipient;
import com.userfront.domain.SavingsAccount;
import com.userfront.domain.SavingsTransaction;
import com.userfront.domain.User;
import com.userfront.service.BankingService;
import com.userfront.service.UserService;

/**
 * Enhanced Banking Service Implementation with comprehensive business logic
 * Implements strict MVC separation and transaction management
 */
@Service
public class BankingServiceImpl implements BankingService {

    @Autowired
    private UserService userService;
    
    @Autowired
    private TransactionDao transactionDao;
    
    // Business rule constants
    private static final BigDecimal MINIMUM_TRANSFER_AMOUNT = new BigDecimal("1.00");
    private static final BigDecimal MAXIMUM_DAILY_TRANSFER = new BigDecimal("10000.00");
    private static final BigDecimal MINIMUM_ACCOUNT_BALANCE = new BigDecimal("0.00");

    @Override
    @Transactional
    public void performInternalTransfer(User user, String transferFrom, String transferTo, BigDecimal amount) throws Exception {
        
        // Validate transfer parameters
        if (amount == null || amount.compareTo(MINIMUM_TRANSFER_AMOUNT) < 0) {
            throw new Exception("Invalid transfer amount. Minimum transfer is $" + MINIMUM_TRANSFER_AMOUNT);
        }
        
        // Check daily transfer limits
        if (!checkDailyTransferLimits(user, amount)) {
            throw new Exception("Transfer exceeds daily limit of $" + MAXIMUM_DAILY_TRANSFER);
        }
        
        PrimaryAccount primaryAccount = user.getPrimaryAccount();
        SavingsAccount savingsAccount = user.getSavingsAccount();
        
        if (primaryAccount == null || savingsAccount == null) {
            throw new Exception("User accounts not properly initialized");
        }
        
        Date transactionDate = new Date();
        
        if ("Primary".equalsIgnoreCase(transferFrom) && "Savings".equalsIgnoreCase(transferTo)) {
            // Transfer from Primary to Savings
            if (!validateTransferRequest(amount, primaryAccount)) {
                throw new Exception("Insufficient funds in primary account");
            }
            
            PrimaryTransaction primaryTxn = new PrimaryTransaction(
                transactionDate, 
                "Internal transfer to Savings Account", 
                "Transfer", 
                "Completed", 
                amount.doubleValue(), 
                calculateProjectedBalance(primaryAccount, amount.negate()), 
                primaryAccount
            );
            
            SavingsTransaction savingsTxn = new SavingsTransaction(
                transactionDate, 
                "Internal transfer from Primary Account", 
                "Transfer", 
                "Completed", 
                amount.doubleValue(), 
                calculateProjectedBalance(savingsAccount, amount), 
                savingsAccount
            );
            
            transactionDao.performAtomicTransfer(primaryAccount, savingsAccount, amount, primaryTxn, savingsTxn);
            
        } else if ("Savings".equalsIgnoreCase(transferFrom) && "Primary".equalsIgnoreCase(transferTo)) {
            // Transfer from Savings to Primary
            if (!validateTransferRequest(amount, savingsAccount)) {
                throw new Exception("Insufficient funds in savings account");
            }
            
            SavingsTransaction savingsTxn = new SavingsTransaction(
                transactionDate, 
                "Internal transfer to Primary Account", 
                "Transfer", 
                "Completed", 
                amount.doubleValue(), 
                calculateProjectedBalance(savingsAccount, amount.negate()), 
                savingsAccount
            );
            
            PrimaryTransaction primaryTxn = new PrimaryTransaction(
                transactionDate, 
                "Internal transfer from Savings Account", 
                "Transfer", 
                "Completed", 
                amount.doubleValue(), 
                calculateProjectedBalance(primaryAccount, amount), 
                primaryAccount
            );
            
            transactionDao.performAtomicTransfer(savingsAccount, primaryAccount, amount, savingsTxn, primaryTxn);
            
        } else {
            throw new Exception("Invalid transfer direction. Must be between Primary and Savings accounts.");
        }
    }

    @Override
    @Transactional
    public void performExternalTransfer(User user, Recipient recipient, String accountType, BigDecimal amount) throws Exception {
        
        // Validate transfer parameters
        if (amount == null || amount.compareTo(MINIMUM_TRANSFER_AMOUNT) < 0) {
            throw new Exception("Invalid transfer amount. Minimum transfer is $" + MINIMUM_TRANSFER_AMOUNT);
        }
        
        // Validate recipient
        if (!validateRecipient(recipient, user)) {
            throw new Exception("Invalid or unauthorized recipient");
        }
        
        // Check daily transfer limits
        if (!checkDailyTransferLimits(user, amount)) {
            throw new Exception("Transfer exceeds daily limit of $" + MAXIMUM_DAILY_TRANSFER);
        }
        
        Date transactionDate = new Date();
        String description = "External transfer to " + recipient.getName();
        
        if ("Primary".equalsIgnoreCase(accountType)) {
            PrimaryAccount primaryAccount = user.getPrimaryAccount();
            
            if (!validateTransferRequest(amount, primaryAccount)) {
                throw new Exception("Insufficient funds in primary account");
            }
            
            PrimaryTransaction transaction = new PrimaryTransaction(
                transactionDate, 
                description, 
                "External Transfer", 
                "Completed", 
                amount.doubleValue(), 
                calculateProjectedBalance(primaryAccount, amount.negate()), 
                primaryAccount
            );
            
            transactionDao.performAtomicExternalTransfer(primaryAccount, amount, transaction, recipient.getName());
            
        } else if ("Savings".equalsIgnoreCase(accountType)) {
            SavingsAccount savingsAccount = user.getSavingsAccount();
            
            if (!validateTransferRequest(amount, savingsAccount)) {
                throw new Exception("Insufficient funds in savings account");
            }
            
            SavingsTransaction transaction = new SavingsTransaction(
                transactionDate, 
                description, 
                "External Transfer", 
                "Completed", 
                amount.doubleValue(), 
                calculateProjectedBalance(savingsAccount, amount.negate()), 
                savingsAccount
            );
            
            transactionDao.performAtomicExternalTransfer(savingsAccount, amount, transaction, recipient.getName());
            
        } else {
            throw new Exception("Invalid account type for external transfer");
        }
    }

    @Override
    public boolean validateTransferRequest(BigDecimal amount, PrimaryAccount sourceAccount) {
        if (amount == null || sourceAccount == null) {
            return false;
        }
        
        // Check minimum transfer amount
        if (amount.compareTo(MINIMUM_TRANSFER_AMOUNT) < 0) {
            return false;
        }
        
        // Check sufficient balance
        BigDecimal projectedBalance = calculateProjectedBalance(sourceAccount, amount.negate());
        return projectedBalance.compareTo(MINIMUM_ACCOUNT_BALANCE) >= 0;
    }

    @Override
    public boolean validateTransferRequest(BigDecimal amount, SavingsAccount sourceAccount) {
        if (amount == null || sourceAccount == null) {
            return false;
        }
        
        // Check minimum transfer amount
        if (amount.compareTo(MINIMUM_TRANSFER_AMOUNT) < 0) {
            return false;
        }
        
        // Check sufficient balance
        BigDecimal projectedBalance = calculateProjectedBalance(sourceAccount, amount.negate());
        return projectedBalance.compareTo(MINIMUM_ACCOUNT_BALANCE) >= 0;
    }

    @Override
    public BigDecimal calculateProjectedBalance(PrimaryAccount account, BigDecimal amount) {
        if (account == null || account.getAccountBalance() == null) {
            return BigDecimal.ZERO;
        }
        return account.getAccountBalance().add(amount);
    }

    @Override
    public BigDecimal calculateProjectedBalance(SavingsAccount account, BigDecimal amount) {
        if (account == null || account.getAccountBalance() == null) {
            return BigDecimal.ZERO;
        }
        return account.getAccountBalance().add(amount);
    }

    @Override
    public boolean validateRecipient(Recipient recipient, User user) {
        if (recipient == null || user == null) {
            return false;
        }
        
        // Verify recipient belongs to the user
        if (recipient.getUser() == null || !recipient.getUser().getId().equals(user.getId())) {
            return false;
        }
        
        // Validate recipient information
        return recipient.getName() != null && !recipient.getName().trim().isEmpty() &&
               recipient.getAccountNumber() != null && !recipient.getAccountNumber().trim().isEmpty();
    }

    @Override
    public boolean checkDailyTransferLimits(User user, BigDecimal amount) {
        if (amount == null) {
            return false;
        }
        
        // Simple daily limit check - in production, this would check actual daily totals from database
        return amount.compareTo(MAXIMUM_DAILY_TRANSFER) <= 0;
    }

    @Override
    public PrimaryAccount getAuthorizedPrimaryAccount(Principal principal) throws Exception {
        if (principal == null) {
            throw new Exception("User not authenticated");
        }
        
        User user = userService.findByUsername(principal.getName());
        if (user == null) {
            throw new Exception("User not found");
        }
        
        PrimaryAccount account = user.getPrimaryAccount();
        if (account == null) {
            throw new Exception("Primary account not found for user");
        }
        
        return account;
    }

    @Override
    public SavingsAccount getAuthorizedSavingsAccount(Principal principal) throws Exception {
        if (principal == null) {
            throw new Exception("User not authenticated");
        }
        
        User user = userService.findByUsername(principal.getName());
        if (user == null) {
            throw new Exception("User not found");
        }
        
        SavingsAccount account = user.getSavingsAccount();
        if (account == null) {
            throw new Exception("Savings account not found for user");
        }
        
        return account;
    }
}