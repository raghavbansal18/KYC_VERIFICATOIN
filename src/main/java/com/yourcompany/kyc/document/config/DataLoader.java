package com.yourcompany.kyc.document.config;

import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.enums.Role;
import com.yourcompany.kyc.document.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
@Profile("local") // Only run in local environment - never in production
public class DataLoader implements CommandLineRunner {
    
    private final UserRepository userRepository;
    
    @Override
    public void run(String... args) {
        log.info("=== Loading initial test data ===");
        
        // Create test users for local testing
        
        // Admin
        User admin = createUserIfNotExists(
                "admin@kyc.com",
                "Admin User",
                "admin-auth-001",
                "9900000001",
                Role.ADMIN
        );
        log.info("Admin user created/exists with ID: {}", admin.getId());
        
        // Verification Requestor
        User requestor = createUserIfNotExists(
                "requestor@kyc.com",
                "Verification Requestor",
                "requestor-auth-001",
                "9900000002",
                Role.VERIFICATION_REQUESTOR
        );
        log.info("Verification Requestor created/exists with ID: {}", requestor.getId());
        
        // Verification Officer 1 (First Officer for Maker-Checker)
        User officer1 = createUserIfNotExists(
                "officer1@kyc.com",
                "Officer One",
                "officer-auth-001",
                "9900000003",
                Role.VERIFICATION_OFFICER
        );
        log.info("Verification Officer 1 created/exists with ID: {}", officer1.getId());
        
        // Verification Officer 2 (Second Officer for Maker-Checker)
        User officer2 = createUserIfNotExists(
                "officer2@kyc.com",
                "Officer Two",
                "officer-auth-002",
                "9900000004",
                Role.VERIFICATION_OFFICER
        );
        log.info("Verification Officer 2 created/exists with ID: {}", officer2.getId());
        
        // Customer 1
        User customer1 = createUserIfNotExists(
                "customer1@example.com",
                "Customer One",
                "customer-auth-001",
                "9900000005",
                Role.CUSTOMER
        );
        log.info("Customer 1 created/exists with ID: {}", customer1.getId());
        
        // Customer 2
        User customer2 = createUserIfNotExists(
                "customer2@example.com",
                "Customer Two",
                "customer-auth-002",
                "9900000006",
                Role.CUSTOMER
        );
        log.info("Customer 2 created/exists with ID: {}", customer2.getId());
        
        log.info("=== Test data loading complete ===");
        log.info("");
        log.info("=== TEST USER IDs ===");
        log.info("Admin ID: {}", admin.getId());
        log.info("Requestor ID: {}", requestor.getId());
        log.info("Officer 1 ID: {}", officer1.getId());
        log.info("Officer 2 ID: {}", officer2.getId());
        log.info("Customer 1 ID: {}", customer1.getId());
        log.info("Customer 2 ID: {}", customer2.getId());
        log.info("=====================");
        log.info("");
        log.info("Swagger UI available at: http://localhost:8080/api/v1/ui");
    }
    
    private User createUserIfNotExists(String email, String name, String authProfileId, String mobile, Role role) {
        // Check by email first
        return userRepository.findByEmail(email)
                .or(() -> userRepository.findByAuthProfileId(authProfileId))
                .orElseGet(() -> {
                    User user = User.builder()
                            .email(email)
                            .name(name)
                            .authProfileId(authProfileId)
                            .mobile(mobile)
                            .role(role)
                            .build();
                    return userRepository.save(user);
                });
    }
}
