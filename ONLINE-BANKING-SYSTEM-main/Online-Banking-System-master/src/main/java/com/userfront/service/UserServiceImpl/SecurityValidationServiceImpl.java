package com.userfront.service.UserServiceImpl;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.userfront.domain.PrimaryAccount;
import com.userfront.domain.Recipient;
import com.userfront.domain.SavingsAccount;
import com.userfront.domain.User;
import com.userfront.service.SecurityValidationService;
import com.userfront.service.UserService;

/**
 * Security Validation Service Implementation
 * Provides comprehensive security checks for banking operations
 */
@Service
public class SecurityValidationServiceImpl implements SecurityValidationService {
    
    private static final Logger logger = LoggerFactory.getLogger(SecurityValidationServiceImpl.class);
    
    @Autowired
    private UserService userService;
    
    // Security constants
    private static final BigDecimal MAX_SINGLE_TRANSFER = new BigDecimal("50000.00");
    private static final BigDecimal MAX_DAILY_TRANSFER = new BigDecimal("100000.00");
    private static final BigDecimal MIN_TRANSFER_AMOUNT = new BigDecimal("0.01");

    @Override
    public boolean validateUserAuthentication(Principal principal) {
        if (principal == null || principal.getName() == null) {
            logSecurityEvent(null, "AUTHENTICATION_CHECK", false, "Null principal or username");
            return false;
        }
        
        try {
            User user = userService.findByUsername(principal.getName());
            boolean isValid = user != null && user.isEnabled();
            
            logSecurityEvent(user, "AUTHENTICATION_CHECK", isValid, 
                isValid ? "User authenticated successfully" : "User not found or disabled");
            
            return isValid;
        } catch (Exception e) {
            logger.error("Error during authentication validation", e);
            return false;
        }
    }

    @Override
    public boolean validateAccountOwnership(User user, PrimaryAccount account) {
        if (user == null || account == null) {
            logSecurityEvent(user, "ACCOUNT_OWNERSHIP_CHECK", false, "Null user or account");
            return false;
        }
        
        boolean isOwner = account.getUser() != null && 
                         account.getUser().getId().equals(user.getId());
        
        logSecurityEvent(user, "ACCOUNT_OWNERSHIP_CHECK", isOwner, 
            "Primary account ownership validation");
        
        return isOwner;
    }

    @Override
    public boolean validateAccountOwnership(User user, SavingsAccount account) {
        if (user == null || account == null) {
            logSecurityEvent(user, "ACCOUNT_OWNERSHIP_CHECK", false, "Null user or savings account");
            return false;
        }
        
        boolean isOwner = account.getUser() != null && 
                         account.getUser().getId().equals(user.getId());
        
        logSecurityEvent(user, "ACCOUNT_OWNERSHIP_CHECK", isOwner, 
            "Savings account ownership validation");
        
        return isOwner;
    }

    @Override
    public boolean validateRecipientAuthorization(User user, Recipient recipient) {
        if (user == null || recipient == null) {
            logSecurityEvent(user, "RECIPIENT_AUTHORIZATION", false, "Null user or recipient");
            return false;
        }
        
        boolean isAuthorized = recipient.getUser() != null && 
                              recipient.getUser().getId().equals(user.getId());
        
        logSecurityEvent(user, "RECIPIENT_AUTHORIZATION", isAuthorized, 
            "Recipient: " + (recipient.getName() != null ? recipient.getName() : "Unknown"));
        
        return isAuthorized;
    }

    @Override
    public boolean validateTransactionLimits(BigDecimal amount, String accountType) {
        if (amount == null) {
            logger.warn("Transaction amount validation failed: null amount");
            return false;
        }
        
        // Check minimum amount
        if (amount.compareTo(MIN_TRANSFER_AMOUNT) < 0) {
            logger.warn("Transaction amount below minimum: {}", amount);
            return false;
        }
        
        // Check maximum single transaction limit
        if (amount.compareTo(MAX_SINGLE_TRANSFER) > 0) {
            logger.warn("Transaction amount exceeds single transaction limit: {}", amount);
            return false;
        }
        
        return true;
    }

    @Override
    public boolean validateDailyLimits(User user, BigDecimal amount) {
        if (user == null || amount == null) {
            logSecurityEvent(user, "DAILY_LIMIT_CHECK", false, "Null user or amount");
            return false;
        }
        
        // Simple daily limit check - in production, this would check actual daily totals
        boolean withinLimits = amount.compareTo(MAX_DAILY_TRANSFER) <= 0;
        
        logSecurityEvent(user, "DAILY_LIMIT_CHECK", withinLimits, 
            "Amount: $" + amount + ", Daily limit: $" + MAX_DAILY_TRANSFER);
        
        return withinLimits;
    }

    @Override
    public boolean validateAccountStatus(PrimaryAccount account) {
        if (account == null) {
            logger.warn("Account status validation failed: null account");
            return false;
        }
        
        // Check if account is active (in a real system, there would be status fields)
        boolean isActive = account.getAccountNumber() > 0 && 
                          account.getAccountBalance() != null;
        
        if (!isActive) {
            logger.warn("Primary account status validation failed for account: {}", 
                account.getAccountNumber());
        }
        
        return isActive;
    }

    @Override
    public boolean validateAccountStatus(SavingsAccount account) {
        if (account == null) {
            logger.warn("Savings account status validation failed: null account");
            return false;
        }
        
        // Check if account is active (in a real system, there would be status fields)
        boolean isActive = account.getAccountNumber() > 0 && 
                          account.getAccountBalance() != null;
        
        if (!isActive) {
            logger.warn("Savings account status validation failed for account: {}", 
                account.getAccountNumber());
        }
        
        return isActive;
    }

    @Override
    public void logSecurityEvent(User user, String action, boolean result, String details) {
        String username = (user != null) ? user.getUsername() : "UNKNOWN";
        String logMessage = String.format(
            "Security Event - User: %s, Action: %s, Result: %s, Details: %s, Timestamp: %s",
            username, action, result ? "SUCCESS" : "FAILURE", details, new Date()
        );
        
        if (result) {
            logger.info(logMessage);
        } else {
            logger.warn(logMessage);
        }
    }
}