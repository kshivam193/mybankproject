package com.userfront.controller;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.userfront.domain.PrimaryAccount;
import com.userfront.domain.Recipient;
import com.userfront.domain.SavingsAccount;
import com.userfront.domain.User;
import com.userfront.service.BankingService;
import com.userfront.service.TransactionService;
import com.userfront.service.UserService;

/**
 * Enhanced Transfer Controller with proper MVC separation
 * Delegates business logic to service layer and handles only presentation concerns
 */
@Controller
@RequestMapping("/transfer")
public class TransferController {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private UserService userService;
    
    @Autowired
    private BankingService bankingService;

    @RequestMapping(value = "/betweenAccounts", method = RequestMethod.GET)
    public String betweenAccounts(Model model) {
        model.addAttribute("transferFrom", "");
        model.addAttribute("transferTo", "");
        model.addAttribute("amount", "");

        return "betweenAccounts";
    }

    /**
     * Enhanced between accounts transfer with comprehensive error handling
     * Delegates all business logic to service layer for proper MVC separation
     */
    @RequestMapping(value = "/betweenAccounts", method = RequestMethod.POST)
    public String betweenAccountsPost(
            @ModelAttribute("transferFrom") String transferFrom,
            @ModelAttribute("transferTo") String transferTo,
            @ModelAttribute("amount") String amount,
            Principal principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            // Input validation at controller level
            if (transferFrom == null || transferFrom.trim().isEmpty() ||
                transferTo == null || transferTo.trim().isEmpty() ||
                amount == null || amount.trim().isEmpty()) {
                
                redirectAttributes.addFlashAttribute("error", "All fields are required for transfer");
                return "redirect:/transfer/betweenAccounts";
            }
            
            // Validate amount format
            BigDecimal transferAmount;
            try {
                transferAmount = new BigDecimal(amount);
                if (transferAmount.compareTo(BigDecimal.ZERO) <= 0) {
                    redirectAttributes.addFlashAttribute("error", "Transfer amount must be positive");
                    return "redirect:/transfer/betweenAccounts";
                }
            } catch (NumberFormatException e) {
                redirectAttributes.addFlashAttribute("error", "Invalid amount format");
                return "redirect:/transfer/betweenAccounts";
            }
            
            // Get user and delegate to service layer
            User user = userService.findByUsername(principal.getName());
            if (user == null) {
                redirectAttributes.addFlashAttribute("error", "User not found");
                return "redirect:/transfer/betweenAccounts";
            }
            
            // Delegate business logic to service layer
            bankingService.performInternalTransfer(user, transferFrom, transferTo, transferAmount);
            
            redirectAttributes.addFlashAttribute("success", 
                "Transfer of $" + amount + " from " + transferFrom + " to " + transferTo + " completed successfully");
            
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Transfer failed: " + e.getMessage());
            return "redirect:/transfer/betweenAccounts";
        }

        return "redirect:/userFront";
    }
    
    @RequestMapping(value = "/recipient", method = RequestMethod.GET)
    public String recipient(Model model, Principal principal) {
        List<Recipient> recipientList = transactionService.findRecipientList(principal);

        Recipient recipient = new Recipient();

        model.addAttribute("recipientList", recipientList);
        model.addAttribute("recipient", recipient);

        return "recipient";
    }

    @RequestMapping(value = "/recipient/save", method = RequestMethod.POST)
    public String recipientPost(@ModelAttribute("recipient") Recipient recipient, Principal principal) {

        User user = userService.findByUsername(principal.getName());
        recipient.setUser(user);
        transactionService.saveRecipient(recipient);

        return "redirect:/transfer/recipient";
    }

    @RequestMapping(value = "/recipient/edit", method = RequestMethod.GET)
    public String recipientEdit(@RequestParam(value = "recipientName") String recipientName, Model model, Principal principal){

        Recipient recipient = transactionService.findRecipientByName(recipientName);
        List<Recipient> recipientList = transactionService.findRecipientList(principal);

        model.addAttribute("recipientList", recipientList);
        model.addAttribute("recipient", recipient);

        return "recipient";
    }

    @RequestMapping(value = "/recipient/delete", method = RequestMethod.GET)
    @Transactional
    public String recipientDelete(@RequestParam(value = "recipientName") String recipientName, Model model, Principal principal){

        transactionService.deleteRecipientByName(recipientName);

        List<Recipient> recipientList = transactionService.findRecipientList(principal);

        Recipient recipient = new Recipient();
        model.addAttribute("recipient", recipient);
        model.addAttribute("recipientList", recipientList);


        return "recipient";
    }

    @RequestMapping(value = "/toSomeoneElse",method = RequestMethod.GET)
    public String toSomeoneElse(Model model, Principal principal) {
        List<Recipient> recipientList = transactionService.findRecipientList(principal);

        model.addAttribute("recipientList", recipientList);
        model.addAttribute("accountType", "");

        return "toSomeoneElse";
    }

    /**
     * Enhanced external transfer with comprehensive validation and error handling
     * Delegates all business logic to service layer for proper MVC separation
     */
    @RequestMapping(value = "/toSomeoneElse",method = RequestMethod.POST)
    public String toSomeoneElsePost(
            @ModelAttribute("recipientName") String recipientName, 
            @ModelAttribute("accountType") String accountType, 
            @ModelAttribute("amount") String amount, 
            Principal principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            // Input validation at controller level
            if (recipientName == null || recipientName.trim().isEmpty() ||
                accountType == null || accountType.trim().isEmpty() ||
                amount == null || amount.trim().isEmpty()) {
                
                redirectAttributes.addFlashAttribute("error", "All fields are required for external transfer");
                return "redirect:/transfer/toSomeoneElse";
            }
            
            // Validate amount format
            BigDecimal transferAmount;
            try {
                transferAmount = new BigDecimal(amount);
                if (transferAmount.compareTo(BigDecimal.ZERO) <= 0) {
                    redirectAttributes.addFlashAttribute("error", "Transfer amount must be positive");
                    return "redirect:/transfer/toSomeoneElse";
                }
            } catch (NumberFormatException e) {
                redirectAttributes.addFlashAttribute("error", "Invalid amount format");
                return "redirect:/transfer/toSomeoneElse";
            }
            
            // Get user and recipient
            User user = userService.findByUsername(principal.getName());
            if (user == null) {
                redirectAttributes.addFlashAttribute("error", "User not found");
                return "redirect:/transfer/toSomeoneElse";
            }
            
            Recipient recipient = transactionService.findRecipientByName(recipientName);
            if (recipient == null) {
                redirectAttributes.addFlashAttribute("error", "Recipient not found");
                return "redirect:/transfer/toSomeoneElse";
            }
            
            // Delegate business logic to service layer
            bankingService.performExternalTransfer(user, recipient, accountType, transferAmount);
            
            redirectAttributes.addFlashAttribute("success", 
                "Transfer of $" + amount + " to " + recipientName + " completed successfully");
            
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "External transfer failed: " + e.getMessage());
            return "redirect:/transfer/toSomeoneElse";
        }

        return "redirect:/userFront";
    }
}
