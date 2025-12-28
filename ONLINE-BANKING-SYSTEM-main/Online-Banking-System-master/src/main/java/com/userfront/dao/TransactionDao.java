package com.userfront.dao;

import java.math.BigDecimal;
import java.util.List;

import com.userfront.domain.PrimaryAccount;
import com.userfront.domain.PrimaryTransaction;
import com.userfront.domain.SavingsAccount;
import com.userfront.domain.SavingsTransaction;

/**
 * Enhanced DAO interface for transaction operations with atomic support
 */
public interface TransactionDao {
    
    /**
     * Perform atomic fund transfer between accounts
     * @param fromAccount Source account
     * @param toAccount Destination account
     * @param amount Transfer amount
     * @param fromTransaction Transaction record for source account
     * @param toTransaction Transaction record for destination account
     * @throws Exception if transfer fails
     */
    void performAtomicTransfer(PrimaryAccount fromAccount, SavingsAccount toAccount, 
                              BigDecimal amount, PrimaryTransaction fromTransaction, 
                              SavingsTransaction toTransaction) throws Exception;
    
    /**
     * Perform atomic fund transfer between savings to primary
     * @param fromAccount Source savings account
     * @param toAccount Destination primary account
     * @param amount Transfer amount
     * @param fromTransaction Transaction record for source account
     * @param toTransaction Transaction record for destination account
     * @throws Exception if transfer fails
     */
    void performAtomicTransfer(SavingsAccount fromAccount, PrimaryAccount toAccount, 
                              BigDecimal amount, SavingsTransaction fromTransaction, 
                              PrimaryTransaction toTransaction) throws Exception;
    
    /**
     * Perform atomic external transfer (to recipient)
     * @param fromAccount Source account
     * @param amount Transfer amount
     * @param transaction Transaction record
     * @param recipientName Recipient name for validation
     * @throws Exception if transfer fails
     */
    void performAtomicExternalTransfer(PrimaryAccount fromAccount, BigDecimal amount, 
                                     PrimaryTransaction transaction, String recipientName) throws Exception;
    
    /**
     * Perform atomic external transfer from savings (to recipient)
     * @param fromAccount Source savings account
     * @param amount Transfer amount
     * @param transaction Transaction record
     * @param recipientName Recipient name for validation
     * @throws Exception if transfer fails
     */
    void performAtomicExternalTransfer(SavingsAccount fromAccount, BigDecimal amount, 
                                     SavingsTransaction transaction, String recipientName) throws Exception;
    
    /**
     * Validate account balance before transaction
     * @param account Account to validate
     * @param amount Amount to check
     * @return true if sufficient balance
     */
    boolean validateSufficientBalance(PrimaryAccount account, BigDecimal amount);
    
    /**
     * Validate savings account balance before transaction
     * @param account Savings account to validate
     * @param amount Amount to check
     * @return true if sufficient balance
     */
    boolean validateSufficientBalance(SavingsAccount account, BigDecimal amount);
    
    /**
     * Get account transaction history with pagination
     * @param accountNumber Account number
     * @param limit Number of transactions to retrieve
     * @return List of transactions
     */
    List<PrimaryTransaction> getPrimaryTransactionHistory(int accountNumber, int limit);
    
    /**
     * Get savings account transaction history with pagination
     * @param accountNumber Account number
     * @param limit Number of transactions to retrieve
     * @return List of transactions
     */
    List<SavingsTransaction> getSavingsTransactionHistory(int accountNumber, int limit);
}