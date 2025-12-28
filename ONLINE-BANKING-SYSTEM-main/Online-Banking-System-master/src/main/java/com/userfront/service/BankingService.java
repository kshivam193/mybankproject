package com.userfront.service;

import java.math.BigDecimal;
import java.security.Principal;

import com.userfront.domain.PrimaryAccount;
import com.userfront.domain.Recipient;
import com.userfront.domain.SavingsAccount;
import com.userfront.domain.User;

/**
 * Enhanced Banking Service Interface with comprehensive business logic
 * Separates business rules from controllers for better MVC architecture
 */
public interface BankingService {
    
    /**
     * Perform secure fund transfer between user's own accounts
     * @param user User performing the transfer
     * @param transferFrom Source account type
     * @param transferTo Destination account type
     * @param amount Transfer amount
     * @throws Exception if transfer fails validation or execution
     */
    void performInternalTransfer(User user, String transferFrom, String transferTo, BigDecimal amount) throws Exception;
    
    /**
     * Perform secure external fund transfer to recipient
     * @param user User performing the transfer
     * @param recipient Transfer recipient
     * @param accountType Source account type
     * @param amount Transfer amount
     * @throws Exception if transfer fails validation or execution
     */
    void performExternalTransfer(User user, Recipient recipient, String accountType, BigDecimal amount) throws Exception;
    
    /**
     * Validate transfer request with comprehensive business rules
     * @param amount Transfer amount
     * @param sourceAccount Source account
     * @return true if transfer is valid
     */
    boolean validateTransferRequest(BigDecimal amount, PrimaryAccount sourceAccount);
    
    /**
     * Validate transfer request for savings account
     * @param amount Transfer amount
     * @param sourceAccount Source savings account
     * @return true if transfer is valid
     */
    boolean validateTransferRequest(BigDecimal amount, SavingsAccount sourceAccount);
    
    /**
     * Calculate account balance after potential transaction
     * @param account Account to calculate for
     * @param amount Transaction amount (positive for credit, negative for debit)
     * @return Projected balance
     */
    BigDecimal calculateProjectedBalance(PrimaryAccount account, BigDecimal amount);
    
    /**
     * Calculate savings account balance after potential transaction
     * @param account Savings account to calculate for
     * @param amount Transaction amount (positive for credit, negative for debit)
     * @return Projected balance
     */
    BigDecimal calculateProjectedBalance(SavingsAccount account, BigDecimal amount);
    
    /**
     * Validate recipient information for external transfers
     * @param recipient Recipient to validate
     * @param user User performing the transfer
     * @return true if recipient is valid for this user
     */
    boolean validateRecipient(Recipient recipient, User user);
    
    /**
     * Apply business rules for daily transfer limits
     * @param user User performing transfers
     * @param amount Current transfer amount
     * @return true if within daily limits
     */
    boolean checkDailyTransferLimits(User user, BigDecimal amount);
    
    /**
     * Get user's primary account with security validation
     * @param principal Authenticated user principal
     * @return Primary account if authorized
     * @throws Exception if user not found or unauthorized
     */
    PrimaryAccount getAuthorizedPrimaryAccount(Principal principal) throws Exception;
    
    /**
     * Get user's savings account with security validation
     * @param principal Authenticated user principal
     * @return Savings account if authorized
     * @throws Exception if user not found or unauthorized
     */
    SavingsAccount getAuthorizedSavingsAccount(Principal principal) throws Exception;
}