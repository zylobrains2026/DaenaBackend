package com.daena.backend.controller;

import com.daena.backend.entity.User;
import com.daena.backend.repository.UserRepository;
import com.daena.backend.tier.model.CustomerProfile;
import com.daena.backend.tier.repository.CustomerProfileRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/customers")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCustomerController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CustomerProfileRepository customerProfileRepository;

    /**
     * GET /api/admin/customers - List all customers with pagination and search
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> listCustomers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String tier,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        
        Page<User> usersPage;
        
        // Simple search - can be enhanced with Specifications if needed
        if (search != null && !search.isBlank()) {
            usersPage = userRepository.findByEmailContainingIgnoreCaseOrFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
                    search, search, search, pageable);
        } else {
            usersPage = userRepository.findAll(pageable);
        }

        // Build response with customer profiles
        Map<String, Object> response = new HashMap<>();
        response.put("content", usersPage.getContent().stream().map(user -> {
            Map<String, Object> customerData = new HashMap<>();
            customerData.put("id", user.getId());
            customerData.put("email", user.getEmail());
            customerData.put("firstName", user.getFirstName());
            customerData.put("lastName", user.getLastName());
            customerData.put("phoneNumber", user.getPhoneNumber());
            customerData.put("enabled", user.getEnabled());
            customerData.put("roles", user.getRoles());
            customerData.put("createdAt", user.getCreatedAt());
            customerData.put("updatedAt", user.getUpdatedAt());
            
            // Add customer profile if exists
            CustomerProfile profile = customerProfileRepository.findByUserId(user.getId()).orElse(null);
            if (profile != null) {
                Map<String, Object> profileData = new HashMap<>();
                profileData.put("tier", profile.getTier());
                profileData.put("lifetimeSpend", profile.getLifetimeSpend());
                profileData.put("annualSpend", profile.getAnnualSpend());
                profileData.put("purchaseCount", profile.getPurchaseCount());
                profileData.put("annualPurchaseCount", profile.getAnnualPurchaseCount());
                profileData.put("isVipInvited", profile.getIsVipInvited());
                profileData.put("isVipEligible", profile.getIsVipEligible());
                profileData.put("emailNotifications", profile.getEmailNotifications());
                profileData.put("smsNotifications", profile.getSmsNotifications());
                profileData.put("marketingEmails", profile.getMarketingEmails());
                customerData.put("profile", profileData);
            }
            
            return customerData;
        }).toList());
        
        response.put("totalElements", usersPage.getTotalElements());
        response.put("totalPages", usersPage.getTotalPages());
        response.put("number", usersPage.getNumber());
        response.put("size", usersPage.getSize());

        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/admin/customers/{id} - Get single customer details
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getCustomer(@PathVariable UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Customer not found"));

        Map<String, Object> customerData = new HashMap<>();
        customerData.put("id", user.getId());
        customerData.put("email", user.getEmail());
        customerData.put("firstName", user.getFirstName());
        customerData.put("lastName", user.getLastName());
        customerData.put("phoneNumber", user.getPhoneNumber());
        customerData.put("enabled", user.getEnabled());
        customerData.put("roles", user.getRoles());
        customerData.put("createdAt", user.getCreatedAt());
        customerData.put("updatedAt", user.getUpdatedAt());

        // Add customer profile
        CustomerProfile profile = customerProfileRepository.findByUserId(user.getId()).orElse(null);
        if (profile != null) {
            Map<String, Object> profileData = new HashMap<>();
            profileData.put("tier", profile.getTier());
            profileData.put("lifetimeSpend", profile.getLifetimeSpend());
            profileData.put("annualSpend", profile.getAnnualSpend());
            profileData.put("purchaseCount", profile.getPurchaseCount());
            profileData.put("annualPurchaseCount", profile.getAnnualPurchaseCount());
            profileData.put("isVipInvited", profile.getIsVipInvited());
            profileData.put("isVipEligible", profile.getIsVipEligible());
            profileData.put("tierUpdatedAt", profile.getTierUpdatedAt());
            profileData.put("tierAnniversaryDate", profile.getTierAnniversaryDate());
            profileData.put("emailNotifications", profile.getEmailNotifications());
            profileData.put("smsNotifications", profile.getSmsNotifications());
            profileData.put("marketingEmails", profile.getMarketingEmails());
            profileData.put("dateOfBirth", profile.getDateOfBirth());
            profileData.put("preferredLanguage", profile.getPreferredLanguage());
            customerData.put("profile", profileData);
        }

        return ResponseEntity.ok(customerData);
    }

    /**
     * PATCH /api/admin/customers/{id}/toggle-enabled - Enable/disable customer account
     */
    @PatchMapping("/{id}/toggle-enabled")
    public ResponseEntity<Map<String, Object>> toggleEnabled(@PathVariable UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Customer not found"));
        
        user.setEnabled(!user.getEnabled());
        userRepository.save(user);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "enabled", user.getEnabled(),
                "message", user.getEnabled() ? "Customer enabled" : "Customer disabled"
        ));
    }

    /**
     * GET /api/admin/customers/stats - Get customer statistics
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        long totalCustomers = userRepository.count();
        long enabledCustomers = userRepository.countByEnabled(true);
        long disabledCustomers = totalCustomers - enabledCustomers;

        // Tier distribution
        Map<String, Long> tierDistribution = new HashMap<>();
        tierDistribution.put("REGULAR", customerProfileRepository.countByTier(com.daena.backend.tier.model.MembershipTier.REGULAR));
        tierDistribution.put("LOYAL", customerProfileRepository.countByTier(com.daena.backend.tier.model.MembershipTier.LOYAL));
        tierDistribution.put("PREMIUM", customerProfileRepository.countByTier(com.daena.backend.tier.model.MembershipTier.PREMIUM));
        tierDistribution.put("VIP", customerProfileRepository.countByTier(com.daena.backend.tier.model.MembershipTier.VIP));

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalCustomers", totalCustomers);
        stats.put("enabledCustomers", enabledCustomers);
        stats.put("disabledCustomers", disabledCustomers);
        stats.put("tierDistribution", tierDistribution);

        return ResponseEntity.ok(stats);
    }
}
