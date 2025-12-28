package com.userfront.service.UserServiceImpl;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.Date;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.userfront.dao.PrimaryAccountDao;
import com.userfront.dao.SavingsAccountDao;
import com.userfront.domain.PrimaryAccount;
import com.userfront.domain.PrimaryTransaction;
import com.userfront.domain.SavingsAccount;
import com.userfront.domain.SavingsTransaction;
import com.userfront.domain.User;
import com.userfront.service.AccountService;
import com.userfront.service.TransactionService;
import com.userfront.service.UserService;

@Service
public class AccountServiceImpl implements AccountService {
	
	private static int nextAccountNumber = 11223145;

    @Autowired
    private PrimaryAccountDao primaryAccountDao;

    @Autowired
    private SavingsAccountDao savingsAccountDao;

    @Autowired
    private UserService userService;
    
    @Autowired
    private TransactionService transactionService;

    public PrimaryAccount createPrimaryAccount() {
        PrimaryAccount primaryAccount = new PrimaryAccount();
        primaryAccount.setAccountBalance(new BigDecimal(0.0));
        primaryAccount.setAccountNumber(accountGen());

        primaryAccountDao.save(primaryAccount);

        return primaryAccountDao.findByAccountNumber(primaryAccount.getAccountNumber());
    }

    public SavingsAccount createSavingsAccount() {
        SavingsAccount savingsAccount = new SavingsAccount();
        savingsAccount.setAccountBalance(new BigDecimal(0.0));
        savingsAccount.setAccountNumber(accountGen());

        savingsAccountDao.save(savingsAccount);

        return savingsAccountDao.findByAccountNumber(savingsAccount.getAccountNumber());
    }
    
    /**
     * Enhanced deposit method with atomic transaction management
     * Includes comprehensive validation and error handling
     */
    @Transactional
    public void deposit(String accountType, double amount, Principal principal) {
        
        // Input validation
        if (amount <= 0) {
            throw new IllegalArgumentException("Deposit amount must be positive");
        }
        
        if (accountType == null || principal == null) {
            throw new IllegalArgumentException("Invalid parameters for deposit");
        }
        
        User user = userService.findByUsername(principal.getName());
        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }
        
        BigDecimal depositAmount = new BigDecimal(amount);
        Date transactionDate = new Date();

        try {
            if (accountType.equalsIgnoreCase("Primary")) {
                PrimaryAccount primaryAccount = user.getPrimaryAccount();
                if (primaryAccount == null) {
                    throw new IllegalStateException("Primary account not found");
                }
                
                // Calculate new balance
                BigDecimal newBalance = primaryAccount.getAccountBalance().add(depositAmount);
                primaryAccount.setAccountBalance(newBalance);
                primaryAccountDao.save(primaryAccount);

                // Create transaction record
                PrimaryTransaction primaryTransaction = new PrimaryTransaction(
                    transactionDate, 
                    "Deposit to Primary Account", 
                    "Deposit", 
                    "Completed", 
                    amount, 
                    newBalance, 
                    primaryAccount
                );
                transactionService.savePrimaryDepositTransaction(primaryTransaction);
                
            } else if (accountType.equalsIgnoreCase("Savings")) {
                SavingsAccount savingsAccount = user.getSavingsAccount();
                if (savingsAccount == null) {
                    throw new IllegalStateException("Savings account not found");
                }
                
                // Calculate new balance
                BigDecimal newBalance = savingsAccount.getAccountBalance().add(depositAmount);
                savingsAccount.setAccountBalance(newBalance);
                savingsAccountDao.save(savingsAccount);

                // Create transaction record
                SavingsTransaction savingsTransaction = new SavingsTransaction(
                    transactionDate, 
                    "Deposit to Savings Account", 
                    "Deposit", 
                    "Completed", 
                    amount, 
                    newBalance, 
                    savingsAccount
                );
                transactionService.saveSavingsDepositTransaction(savingsTransaction);
                
            } else {
                throw new IllegalArgumentException("Invalid account type: " + accountType);
            }
            
        } catch (Exception e) {
            throw new RuntimeException("Deposit transaction failed: " + e.getMessage(), e);
        }
    }
    
    /**
     * Enhanced withdraw method with atomic transaction management
     * Includes comprehensive validation and balance checking
     */
    @Transactional
    public void withdraw(String accountType, double amount, Principal principal) {
        
        // Input validation
        if (amount <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be positive");
        }
        
        if (accountType == null || principal == null) {
            throw new IllegalArgumentException("Invalid parameters for withdrawal");
        }
        
        User user = userService.findByUsername(principal.getName());
        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }
        
        BigDecimal withdrawAmount = new BigDecimal(amount);
        Date transactionDate = new Date();

        try {
            if (accountType.equalsIgnoreCase("Primary")) {
                PrimaryAccount primaryAccount = user.getPrimaryAccount();
                if (primaryAccount == null) {
                    throw new IllegalStateException("Primary account not found");
                }
                
                // Check sufficient balance
                if (primaryAccount.getAccountBalance().compareTo(withdrawAmount) < 0) {
                    throw new IllegalArgumentException("Insufficient funds in primary account");
                }
                
                // Calculate new balance
                BigDecimal newBalance = primaryAccount.getAccountBalance().subtract(withdrawAmount);
                primaryAccount.setAccountBalance(newBalance);
                primaryAccountDao.save(primaryAccount);

                // Create transaction record
                PrimaryTransaction primaryTransaction = new PrimaryTransaction(
                    transactionDate, 
                    "Withdrawal from Primary Account", 
                    "Withdrawal", 
                    "Completed", 
                    amount, 
                    newBalance, 
                    primaryAccount
                );
                transactionService.savePrimaryWithdrawTransaction(primaryTransaction);
                
            } else if (accountType.equalsIgnoreCase("Savings")) {
                SavingsAccount savingsAccount = user.getSavingsAccount();
                if (savingsAccount == null) {
                    throw new IllegalStateException("Savings account not found");
                }
                
                // Check sufficient balance
                if (savingsAccount.getAccountBalance().compareTo(withdrawAmount) < 0) {
                    throw new IllegalArgumentException("Insufficient funds in savings account");
                }
                
                // Calculate new balance
                BigDecimal newBalance = savingsAccount.getAccountBalance().subtract(withdrawAmount);
                savingsAccount.setAccountBalance(newBalance);
                savingsAccountDao.save(savingsAccount);

                // Create transaction record
                SavingsTransaction savingsTransaction = new SavingsTransaction(
                    transactionDate, 
                    "Withdrawal from Savings Account", 
                    "Withdrawal", 
                    "Completed", 
                    amount, 
                    newBalance, 
                    savingsAccount
                );
                transactionService.saveSavingsWithdrawTransaction(savingsTransaction);
                
            } else {
                throw new IllegalArgumentException("Invalid account type: " + accountType);
            }
            
        } catch (Exception e) {
            throw new RuntimeException("Withdrawal transaction failed: " + e.getMessage(), e);
        }
    }
    
    private int accountGen() {
        return ++nextAccountNumber;
    }

	

}
