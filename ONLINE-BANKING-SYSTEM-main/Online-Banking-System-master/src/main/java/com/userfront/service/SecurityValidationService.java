package com.userfront.service;

import java.math.BigDecimal;
import java.security.Principal;

import com.userfront.domain.PrimaryAccount;
import com.userfront.domain.Recipient;
import com.userfront.domain.SavingsAccount;
import com.userfront.domain.User;

/**
 * Security Validation Service Interface
 * Centralizes all security checks and validation logic
 */
public interface SecurityValidationService {
    
    /**
     * Validate user authentication and authorization
     * @param principal Authenticated user principal
     * @return true if user is properly authenticated
     */
    boolean validateUserAuthentication(Principal principal);
    
    /**
     * Validate account ownership
     * @param user User to validate
     * @param account Account to check ownership
     * @return true if user owns the account
     */
    boolean validateAccountOwnership(User user, PrimaryAccount account);
    
    /**
     * Validate savings account ownership
     * @param user User to validate
     * @param account Savings account to check ownership
     * @return true if user owns the account
     */
    boolean validateAccountOwnership(User user, SavingsAccount account);
    
    /**
     * Validate recipient authorization for user
     * @param user User performing transfer
     * @param recipient Recipient to validate
     * @return true if recipient is authorized for this user
     */
    boolean validateRecipientAuthorization(User user, Recipient recipient);
    
    /**
     * Validate transaction amount limits
     * @param amount Transaction amount
     * @param accountType Account type (Primary/Savings)
     * @return true if amount is within limits
     */
    boolean validateTransactionLimits(BigDecimal amount, String accountType);
    
    /**
     * Validate daily transaction limits for user
     * @param user User to check limits for
     * @param amount Current transaction amount
     * @return true if within daily limits
     */
    boolean validateDailyLimits(User user, BigDecimal amount);
    
    /**
     * Validate account status for transactions
     * @param account Account to validate
     * @return true if account is active and can perform transactions
     */
    boolean validateAccountStatus(PrimaryAccount account);
    
    /**
     * Validate savings account status for transactions
     * @param account Savings account to validate
     * @return true if account is active and can perform transactions
     */
    boolean validateAccountStatus(SavingsAccount account);
    
    /**
     * Log security event for audit trail
     * @param user User involved in event
     * @param action Action performed
     * @param result Success or failure
     * @param details Additional details
     */
    void logSecurityEvent(User user, String action, boolean result, String details);
}