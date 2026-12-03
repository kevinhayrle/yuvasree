package com.nexabank.gateway.web;

import com.nexabank.gateway.client.VaultClient;
import com.nexabank.gateway.client.VaultUnavailableException;
import com.nexabank.gateway.dto.AccountOverview;
import com.nexabank.gateway.dto.LedgerEntry;
import com.nexabank.gateway.dto.PaymentRequest;
import com.nexabank.gateway.dto.PaymentResult;
import com.nexabank.gateway.service.PaymentRouter;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;

/** Serves the browser pages: sign-in, Super Admin console and Customer dashboard. */
@Controller
public class PortalController {

    private final VaultClient vault;
    private final PaymentRouter router;
    private final CardOwnerRegistry owners;

    public PortalController(VaultClient vault, PaymentRouter router, CardOwnerRegistry owners) {
        this.vault = vault;
        this.router = router;
        this.owners = owners;
    }

    @GetMapping("/login")
    public String login() {
        return "signin";
    }

    /** After sign-in every role is redirected to its own page. */
    @GetMapping("/")
    public String home(Authentication authentication) {
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));
        return admin ? "redirect:/admin" : "redirect:/customer";
    }

    // ---------------- Super Admin ----------------

    @GetMapping("/admin")
    public String admin(Model model, Principal principal) {
        model.addAttribute("username", principal.getName());
        List<LedgerEntry> entries;
        try {
            entries = vault.allTransactions();
        } catch (VaultUnavailableException e) {
            entries = List.of();
            model.addAttribute("error", e.getMessage());
        }
        long approved = entries.stream().filter(t -> "SUCCESS".equals(t.getStatus())).count();
        model.addAttribute("transactions", entries);
        model.addAttribute("totalCount", entries.size());
        model.addAttribute("approvedCount", approved);
        model.addAttribute("declinedCount", entries.size() - approved);
        return "admin-dashboard";
    }

    // ---------------- Customer ----------------

    @GetMapping("/customer")
    public String customer(Model model, Principal principal) {
        model.addAttribute("username", principal.getName());
        try {
            AccountOverview overview = vault.summary(owners.cardOf(principal.getName()));
            model.addAttribute("summary", overview);
        } catch (VaultUnavailableException e) {
            model.addAttribute("error", e.getMessage());
        }
        return "customer-dashboard";
    }

    /** A customer top-up goes through exactly the same routing logic as the public API. */
    @PostMapping("/customer/topup")
    public String topUp(@RequestParam String amount, @RequestParam String pin,
                        Principal principal, RedirectAttributes redirect) {
        BigDecimal value;
        try {
            value = new BigDecimal(amount.trim());
        } catch (NumberFormatException e) {
            redirect.addFlashAttribute("flashOk", false);
            redirect.addFlashAttribute("flashMessage", "Please enter a valid amount");
            return "redirect:/customer";
        }

        PaymentRequest request = new PaymentRequest(owners.cardOf(principal.getName()), pin, value, "topup");
        ResponseEntity<PaymentResult> result = router.route(request);
        PaymentResult body = result.getBody();

        redirect.addFlashAttribute("flashOk", result.getStatusCode().is2xxSuccessful());
        redirect.addFlashAttribute("flashMessage", body == null ? "Unexpected error" : body.message());
        return "redirect:/customer";
    }
}
