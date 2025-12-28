package com.userfront.dao;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.userfront.domain.PrimaryAccount;
import com.userfront.domain.PrimaryTransaction;
import com.userfront.domain.SavingsAccount;
import com.userfront.domain.SavingsTransaction;

/**
 * Enhanced DAO implementation with JDBC Transaction Management
 * Ensures atomic operations for all fund transfers
 */
@Repository
public class TransactionDaoImpl implements TransactionDao {

    @Autowired
    private PrimaryAccountDao primaryAccountDao;
    
    @Autowired
    private SavingsAccountDao savingsAccountDao;
    
    @Autowired
    private PrimaryTransactionDao primaryTransactionDao;
    
    @Autowired
    private SavingsTransactionDao savingsTransactionDao;

    /**
     * Atomic transfer from Primary to Savings account
     * Uses SERIALIZABLE isolation to prevent concurrent modification issues
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, 
                   isolation = Isolation.SERIALIZABLE, 
                   rollbackFor = Exception.class)
    public void performAtomicTransfer(PrimaryAccount fromAccount, SavingsAccount toAccount, 
                                    BigDecimal amount, PrimaryTransaction fromTransaction, 
                                    SavingsTransaction toTransaction) throws Exception {
        
        // Validate sufficient balance
        if (!validateSufficientBalance(fromAccount, amount)) {
            throw new Exception("Insufficient balance in primary account");
        }
        
        try {
            // Debit from primary account
            fromAccount.setAccountBalance(fromAccount.getAccountBalance().subtract(amount));
            primaryAccountDao.save(fromAccount);
            
            // Credit to savings account
            toAccount.setAccountBalance(toAccount.getAccountBalance().add(amount));
            savingsAccountDao.save(toAccount);
            
            // Record transactions
            primaryTransactionDao.save(fromTransaction);
            savingsTransactionDao.save(toTransaction);
            
        } catch (Exception e) {
            // Transaction will be automatically rolled back due to @Transactional annotation
            throw new Exception("Transfer failed: " + e.getMessage(), e);
        }
    }

    /**
     * Atomic transfer from Savings to Primary account
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, 
                   isolation = Isolation.SERIALIZABLE, 
                   rollbackFor = Exception.class)
    public void performAtomicTransfer(SavingsAccount fromAccount, PrimaryAccount toAccount, 
                                    BigDecimal amount, SavingsTransaction fromTransaction, 
                                    PrimaryTransaction toTransaction) throws Exception {
        
        // Validate sufficient balance
        if (!validateSufficientBalance(fromAccount, amount)) {
            throw new Exception("Insufficient balance in savings account");
        }
        
        try {
            // Debit from savings account
            fromAccount.setAccountBalance(fromAccount.getAccountBalance().subtract(amount));
            savingsAccountDao.save(fromAccount);
            
            // Credit to primary account
            toAccount.setAccountBalance(toAccount.getAccountBalance().add(amount));
            primaryAccountDao.save(toAccount);
            
            // Record transactions
            savingsTransactionDao.save(fromTransaction);
            primaryTransactionDao.save(toTransaction);
            
        } catch (Exception e) {
            throw new Exception("Transfer failed: " + e.getMessage(), e);
        }
    }

    /**
     * Atomic external transfer from Primary account
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, 
                   isolation = Isolation.SERIALIZABLE, 
                   rollbackFor = Exception.class)
    public void performAtomicExternalTransfer(PrimaryAccount fromAccount, BigDecimal amount, 
                                            PrimaryTransaction transaction, String recipientName) throws Exception {
        
        // Validate sufficient balance
        if (!validateSufficientBalance(fromAccount, amount)) {
            throw new Exception("Insufficient balance for external transfer");
        }
        
        // Additional security check for recipient
        if (recipientName == null || recipientName.trim().isEmpty()) {
            throw new Exception("Invalid recipient information");
        }
        
        try {
            // Debit from account
            fromAccount.setAccountBalance(fromAccount.getAccountBalance().subtract(amount));
            primaryAccountDao.save(fromAccount);
            
            // Record transaction
            primaryTransactionDao.save(transaction);
            
        } catch (Exception e) {
            throw new Exception("External transfer failed: " + e.getMessage(), e);
        }
    }

    /**
     * Atomic external transfer from Savings account
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, 
                   isolation = Isolation.SERIALIZABLE, 
                   rollbackFor = Exception.class)
    public void performAtomicExternalTransfer(SavingsAccount fromAccount, BigDecimal amount, 
                                            SavingsTransaction transaction, String recipientName) throws Exception {
        
        // Validate sufficient balance
        if (!validateSufficientBalance(fromAccount, amount)) {
            throw new Exception("Insufficient balance for external transfer");
        }
        
        // Additional security check for recipient
        if (recipientName == null || recipientName.trim().isEmpty()) {
            throw new Exception("Invalid recipient information");
        }
        
        try {
            // Debit from account
            fromAccount.setAccountBalance(fromAccount.getAccountBalance().subtract(amount));
            savingsAccountDao.save(fromAccount);
            
            // Record transaction
            savingsTransactionDao.save(transaction);
            
        } catch (Exception e) {
            throw new Exception("External transfer failed: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean validateSufficientBalance(PrimaryAccount account, BigDecimal amount) {
        return account.getAccountBalance().compareTo(amount) >= 0;
    }

    @Override
    public boolean validateSufficientBalance(SavingsAccount account, BigDecimal amount) {
        return account.getAccountBalance().compareTo(amount) >= 0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PrimaryTransaction> getPrimaryTransactionHistory(int accountNumber, int limit) {
        PrimaryAccount account = primaryAccountDao.findByAccountNumber(accountNumber);
        if (account != null && account.getPrimaryTransactionList() != null) {
            List<PrimaryTransaction> transactions = account.getPrimaryTransactionList();
            return transactions.size() > limit ? 
                   transactions.subList(0, limit) : transactions;
        }
        return null;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SavingsTransaction> getSavingsTransactionHistory(int accountNumber, int limit) {
        SavingsAccount account = savingsAccountDao.findByAccountNumber(accountNumber);
        if (account != null && account.getSavingsTransactionList() != null) {
            List<SavingsTransaction> transactions = account.getSavingsTransactionList();
            return transactions.size() > limit ? 
                   transactions.subList(0, limit) : transactions;
        }
        return null;
    }
}