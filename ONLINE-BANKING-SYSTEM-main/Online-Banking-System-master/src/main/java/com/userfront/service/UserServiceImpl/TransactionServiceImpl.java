package com.userfront.service.UserServiceImpl;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.userfront.dao.PrimaryAccountDao;
import com.userfront.dao.PrimaryTransactionDao;
import com.userfront.dao.RecipientDao;
import com.userfront.dao.SavingsAccountDao;
import com.userfront.dao.SavingsTransactionDao;
import com.userfront.domain.PrimaryAccount;
import com.userfront.domain.PrimaryTransaction;
import com.userfront.domain.Recipient;
import com.userfront.domain.SavingsAccount;
import com.userfront.domain.SavingsTransaction;
import com.userfront.domain.User;
import com.userfront.service.BankingService;
import com.userfront.service.TransactionService;
import com.userfront.service.UserService;

@Service
public class TransactionServiceImpl implements TransactionService {
	
	@Autowired
	private UserService userService;
	
	@Autowired
	private BankingService bankingService;
	
	@Autowired
	private PrimaryTransactionDao primaryTransactionDao;
	
	@Autowired
	private SavingsTransactionDao savingsTransactionDao;
	
	@Autowired
	private PrimaryAccountDao primaryAccountDao;
	
	@Autowired
	private SavingsAccountDao savingsAccountDao;
	
	@Autowired
	private RecipientDao recipientDao;
	

	public List<PrimaryTransaction> findPrimaryTransactionList(String username){
        User user = userService.findByUsername(username);
        List<PrimaryTransaction> primaryTransactionList = user.getPrimaryAccount().getPrimaryTransactionList();

        return primaryTransactionList;
    }

    public List<SavingsTransaction> findSavingsTransactionList(String username) {
        User user = userService.findByUsername(username);
        List<SavingsTransaction> savingsTransactionList = user.getSavingsAccount().getSavingsTransactionList();

        return savingsTransactionList;
    }

    public void savePrimaryDepositTransaction(PrimaryTransaction primaryTransaction) {
        primaryTransactionDao.save(primaryTransaction);
    }

    public void saveSavingsDepositTransaction(SavingsTransaction savingsTransaction) {
        savingsTransactionDao.save(savingsTransaction);
    }
    
    public void savePrimaryWithdrawTransaction(PrimaryTransaction primaryTransaction) {
        primaryTransactionDao.save(primaryTransaction);
    }

    public void saveSavingsWithdrawTransaction(SavingsTransaction savingsTransaction) {
        savingsTransactionDao.save(savingsTransaction);
    }
    
    /**
     * Enhanced between accounts transfer with atomic transaction management
     * Delegates business logic to BankingService for proper MVC separation
     */
    @Transactional
    public void betweenAccountsTransfer(String transferFrom, String transferTo, String amount, PrimaryAccount primaryAccount, SavingsAccount savingsAccount) throws Exception {
        
        // Input validation
        if (transferFrom == null || transferTo == null || amount == null) {
            throw new Exception("Invalid transfer parameters");
        }
        
        BigDecimal transferAmount;
        try {
            transferAmount = new BigDecimal(amount);
        } catch (NumberFormatException e) {
            throw new Exception("Invalid amount format");
        }
        
        // Get user from account
        User user = primaryAccount.getUser();
        if (user == null) {
            throw new Exception("User not found for account");
        }
        
        // Delegate to business service for atomic transaction
        bankingService.performInternalTransfer(user, transferFrom, transferTo, transferAmount);
    }
    
    public List<Recipient> findRecipientList(Principal principal) {
        String username = principal.getName();
        List<Recipient> recipientList = recipientDao.findAll().stream() 			//convert list to stream
                .filter(recipient -> username.equals(recipient.getUser().getUsername()))	//filters the line, equals to username
                .collect(Collectors.toList());

        return recipientList;
    }

    public Recipient saveRecipient(Recipient recipient) {
        return recipientDao.save(recipient);
    }

    public Recipient findRecipientByName(String recipientName) {
        return recipientDao.findByName(recipientName);
    }

    public void deleteRecipientByName(String recipientName) {
        recipientDao.deleteByName(recipientName);
    }
    
    /**
     * Enhanced external transfer with atomic transaction management
     * Delegates business logic to BankingService for proper MVC separation
     */
    @Transactional
    public void toSomeoneElseTransfer(Recipient recipient, String accountType, String amount, PrimaryAccount primaryAccount, SavingsAccount savingsAccount) {
        
        try {
            // Input validation
            if (recipient == null || accountType == null || amount == null) {
                throw new Exception("Invalid transfer parameters");
            }
            
            BigDecimal transferAmount;
            try {
                transferAmount = new BigDecimal(amount);
            } catch (NumberFormatException e) {
                throw new Exception("Invalid amount format");
            }
            
            // Get user from account
            User user = primaryAccount.getUser();
            if (user == null) {
                throw new Exception("User not found for account");
            }
            
            // Delegate to business service for atomic transaction
            bankingService.performExternalTransfer(user, recipient, accountType, transferAmount);
            
        } catch (Exception e) {
            // Log error and rethrow as runtime exception for transaction rollback
            throw new RuntimeException("External transfer failed: " + e.getMessage(), e);
        }
    }
}
