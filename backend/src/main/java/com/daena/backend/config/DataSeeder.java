package com.daena.backend.config;

import com.daena.backend.entity.User;
import com.daena.backend.productCategory.model.SizeGuideTemplate;
import com.daena.backend.productCategory.repository.SizeGuideTemplateRepository;
import com.daena.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class DataSeeder implements CommandLineRunner {

    // ── Injected repositories / services ──────────────────────────────────────

    private final UserRepository            userRepository;
    private final PasswordEncoder           passwordEncoder;
    private final SizeGuideTemplateRepository sizeGuideTemplateRepository;

    // ── Admin credentials — read from application.properties / env vars ───────

    @Value("${app.seed.admin.email}")
    private String adminEmail;

    @Value("${app.seed.admin.password}")
    private String adminPassword;

    @Value("${app.seed.admin.first-name}")
    private String adminFirstName;

    @Value("${app.seed.admin.last-name}")
    private String adminLastName;

    // ── Constructor injection (preferred over @Autowired) ────────────────────

    public DataSeeder(UserRepository userRepository,
                      PasswordEncoder passwordEncoder,
                      SizeGuideTemplateRepository sizeGuideTemplateRepository) {
        this.userRepository            = userRepository;
        this.passwordEncoder           = passwordEncoder;
        this.sizeGuideTemplateRepository = sizeGuideTemplateRepository;
    }

    // ── Entry point ───────────────────────────────────────────────────────────

    @Override
    public void run(String... args) {
        seedAdminUser();
        seedDevAdmin();
        seedSizeGuideTemplates();
    }

    // ── Admin user ────────────────────────────────────────────────────────────
    // Credentials come from:
    //   Dev   → application.properties defaults (ADMIN_EMAIL / ADMIN_PASSWORD)
    //   Prod  → environment variables ADMIN_EMAIL / ADMIN_PASSWORD

    private void seedAdminUser() {
        if (adminPassword == null || adminPassword.isBlank()) {
            System.out.println("Skipping admin seed: ADMIN_PASSWORD is not set");
            return;
        }
        try {
            var existingOpt = userRepository.findByEmail(adminEmail);
            if (existingOpt.isPresent()) {
                // Always sync password so local dev credentials stay current
                User admin = existingOpt.get();
                admin.setPassword(passwordEncoder.encode(adminPassword));
                admin.setRoles(Set.of(User.Role.ADMIN, User.Role.SUPER_ADMIN, User.Role.SELLER));
                admin.setEnabled(true);
                userRepository.save(admin);
                System.out.println("✅ Admin password synced: " + adminEmail);
                return;
            }

            User admin = new User();
            admin.setEmail(adminEmail);
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setFirstName(adminFirstName);
            admin.setLastName(adminLastName);
            admin.setPhoneNumber("");
            admin.setRoles(Set.of(User.Role.ADMIN, User.Role.SUPER_ADMIN, User.Role.SELLER));
            admin.setEnabled(true);
            userRepository.save(admin);

            System.out.println("✅ Admin user seeded: " + adminEmail);
            System.out.println("   Roles: ADMIN, SUPER_ADMIN, SELLER");
        } catch (Exception e) {
            System.err.println("⚠️  Admin seeder error (non-fatal): " + e.getMessage());
        }
    }

    // ── Dev admin (quick local login) ─────────────────────────────────────────

    private void seedDevAdmin() {
        try {
            var existing = userRepository.findByEmail("admin@ecommerce.com");
            if (existing.isPresent()) {
                User u = existing.get();
                u.setPassword(passwordEncoder.encode("admin123"));
                u.setRoles(Set.of(User.Role.ADMIN, User.Role.SUPER_ADMIN, User.Role.SELLER));
                u.setEnabled(true);
                userRepository.save(u);
                System.out.println("✅ Dev admin password synced: admin@ecommerce.com");
            } else {
                User u = new User();
                u.setEmail("admin@ecommerce.com");
                u.setPassword(passwordEncoder.encode("admin123"));
                u.setFirstName("Admin");
                u.setLastName("Dev");
                u.setPhoneNumber("");
                u.setRoles(Set.of(User.Role.ADMIN, User.Role.SUPER_ADMIN, User.Role.SELLER));
                u.setEnabled(true);
                userRepository.save(u);
                System.out.println("✅ Dev admin seeded: admin@ecommerce.com / admin123");
            }
        } catch (Exception e) {
            System.err.println("⚠️  Dev admin seeder error (non-fatal): " + e.getMessage());
        }
    }

    // ── Size guide templates ──────────────────────────────────────────────────

    private void seedSizeGuideTemplates() {
        try {
            if (!sizeGuideTemplateRepository.existsByName("Upper Body Standard")) {
                sizeGuideTemplateRepository.save(new SizeGuideTemplate(
                    "Upper Body Standard",
                    "Standard template for tops, jumpers, shirts and jackets",
                    List.of("XS", "S", "M", "L", "XL", "XXL"),
                    List.of("Length", "Chest", "Shoulder", "Sleeve Length", "Bicep", "Neck", "Hem Width")
                ));
                System.out.println("✅ Seeded size guide: Upper Body Standard");
            }

            if (!sizeGuideTemplateRepository.existsByName("Bottoms Standard")) {
                sizeGuideTemplateRepository.save(new SizeGuideTemplate(
                    "Bottoms Standard",
                    "Standard template for trousers, jeans and shorts",
                    List.of("30", "31", "32", "33", "34", "36"),
                    List.of("Waist", "Inseam", "Hip", "Thigh", "Leg Opening")
                ));
                System.out.println("✅ Seeded size guide: Bottoms Standard");
            }

            if (!sizeGuideTemplateRepository.existsByName("Accessories / One Size")) {
                sizeGuideTemplateRepository.save(new SizeGuideTemplate(
                    "Accessories / One Size",
                    "Template for accessories and one-size garments",
                    List.of("ONE SIZE"),
                    List.of("Length", "Width")
                ));
                System.out.println("✅ Seeded size guide: Accessories / One Size");
            }
        } catch (Exception e) {
            System.err.println("⚠️  Size guide template seeder error (non-fatal): " + e.getMessage());
        }
    }
}
