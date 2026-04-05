package com.ai.casemind.config;

import com.ai.casemind.model.*;
import com.ai.casemind.repository.DocumentRepository;
import com.ai.casemind.repository.TenantRepository;
import com.ai.casemind.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private com.ai.casemind.repository.EvaluationResultRepository evaluationResultRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        seedEvaluationData();
        User platformAdmin = userRepository.findByEmail("admin@casemind.ai").orElse(null);
        if (platformAdmin == null) {
            // Create a System Tenant for the Platform Admin
            Tenant systemTenant = tenantRepository.findBySlug("system")
                    .orElseGet(() -> {
                        Tenant t = new Tenant();
                        t.setName("CaseMind System");
                        t.setSlug("system");
                        t.setAdminEmail("admin@casemind.ai");
                        t.setStatus(TenantStatus.ACTIVE);
                        return tenantRepository.save(t);
                    });

            platformAdmin = User.builder()
                    .email("admin@casemind.ai")
                    .fullName("Platform Admin")
                    .passwordHash(passwordEncoder.encode("admin123"))
                    .role(UserRole.ROLE_PLATFORM_ADMIN)
                    .status(UserStatus.ACTIVE)
                    .tenantId(systemTenant.getId())
                    .build();
            userRepository.save(platformAdmin);
            log.info("Default PLATFORM_ADMIN created with System Tenant: admin@casemind.ai / admin123");
        } else if (platformAdmin.getTenantId() == null) {
             Tenant systemTenant = tenantRepository.findBySlug("system")
                    .orElseGet(() -> {
                        Tenant t = new Tenant();
                        t.setName("CaseMind System");
                        t.setSlug("system");
                        t.setAdminEmail("admin@casemind.ai");
                        t.setStatus(TenantStatus.ACTIVE);
                        return tenantRepository.save(t);
                    });
             platformAdmin.setTenantId(systemTenant.getId());
             userRepository.save(platformAdmin);
             log.info("Existing PLATFORM_ADMIN updated with System Tenant ID.");

             // Seed a sample document for the Platform Admin's Real Case
             if (documentRepository.findAllByTenantIdAndCaseId(systemTenant.getId(), "Case-2024-001").isEmpty()) {
                Document doc = Document.builder()
                        .tenantId(systemTenant.getId())
                        .caseId("Case-2024-001")
                        .originalFilename("Privacy_Policy_v2.pdf")
                        .storedPath("/mock/path/privacy.pdf")
                        .status(DocumentStatus.PROCESSED)
                        .uploadedBy("admin@casemind.ai")
                        .build();
                documentRepository.save(doc);
                log.info("Seeded sample document for Case-2024-001");
             }
        }

        if (userRepository.findByEmail("admin@tenanta.com").isEmpty()) {
            // Ensure tenant exists
            Tenant tenant = tenantRepository.findBySlug("tenant-a")
                    .orElseGet(() -> {
                        Tenant t = new Tenant();
                        t.setName("Law Firm A");
                        t.setSlug("tenant-a");
                        t.setAdminEmail("admin@tenanta.com");
                        t.setStatus(TenantStatus.ACTIVE);
                        return tenantRepository.save(t);
                    });

            User tenantAdmin = User.builder()
                    .email("admin@tenanta.com")
                    .fullName("Tenant Admin")
                    .passwordHash(passwordEncoder.encode("password"))
                    .role(UserRole.ROLE_TENANT_ADMIN)
                    .status(UserStatus.ACTIVE)
                    .tenantId(tenant.getId())
                    .build();
            userRepository.save(tenantAdmin);
            log.info("Default TENANT_ADMIN created: admin@tenanta.com / password");
        }

        // Demo Mode Seeding
        if (userRepository.findByEmail("demo@casemind.ai").isEmpty()) {
            Tenant demoTenant = tenantRepository.findBySlug("demo-firm")
                    .orElseGet(() -> {
                        Tenant t = new Tenant();
                        t.setName("Demo Law Firm");
                        t.setSlug("demo-firm");
                        t.setAdminEmail("demo@casemind.ai");
                        t.setStatus(TenantStatus.ACTIVE);
                        return tenantRepository.save(t);
                    });

            User demoUser = User.builder()
                    .email("demo@casemind.ai")
                    .fullName("Demo User")
                    .passwordHash(passwordEncoder.encode("password123"))
                    .role(UserRole.ROLE_TENANT_ADMIN)
                    .status(UserStatus.ACTIVE)
                    .tenantId(demoTenant.getId())
                    .build();
            userRepository.save(demoUser);

            // Seed demo documents to show in the list
            if (documentRepository.findAllByTenantId(demoTenant.getId()).isEmpty()) {
                Document doc1 = Document.builder()
                        .tenantId(demoTenant.getId())
                        .caseId("demo-case-001")
                        .originalFilename("Standard_Vendor_Agreement.pdf")
                        .storedPath("/mock/path/agreement.pdf")
                        .status(DocumentStatus.PROCESSED)
                        .uploadedBy("demo@casemind.ai")
                        .build();
                documentRepository.save(doc1);

                Document doc2 = Document.builder()
                        .tenantId(demoTenant.getId())
                        .caseId("demo-case-001")
                        .originalFilename("Professional_Services_Agreement.pdf")
                        .storedPath("/mock/path/services.pdf")
                        .status(DocumentStatus.PROCESSED)
                        .uploadedBy("demo@casemind.ai")
                        .build();
                documentRepository.save(doc2);
            }
            log.info("Demo environment seeded: demo@casemind.ai / password123 (2 docs)");
        }
    }

    private void seedEvaluationData() {
        if (evaluationResultRepository.count() > 3) return; // Already seeded enough

        Tenant systemTenant = tenantRepository.findBySlug("system").orElse(null);
        if (systemTenant == null) return;

        java.util.List<EvaluationResult> samples = new java.util.ArrayList<>();

        // Case 1: Liability Cap
        samples.add(EvaluationResult.builder()
                .tenantId(systemTenant.getId())
                .caseId("LEGAL-EVAL-MOCK")
                .question("What is the maximum liability for the provider?")
                .answer("The provider's liability is limited to $10,000 or the total fees paid, whichever is greater.")
                .groundTruth("Liability is capped at the greater of $10k or total fees.")
                .faithfulness(0.95)
                .answerRelevancy(0.98)
                .contextPrecision(1.0)
                .latencyMs(2450.0)
                .contexts(java.util.List.of("Section 8.1: Professional Liability. Provider's aggregate liability under this Agreement shall not exceed ten thousand dollars ($10,000) or the total fees paid by Customer to Provider in the preceding 12 months, whichever is greater."))
                .build());

        // Case 2: Termination Notice
        samples.add(EvaluationResult.builder()
                .tenantId(systemTenant.getId())
                .caseId("LEGAL-EVAL-MOCK")
                .question("How many days notice are required for termination for convenience?")
                .answer("Termination for convenience requires a 30-day written notice.")
                .groundTruth("30 days written notice.")
                .faithfulness(1.0)
                .answerRelevancy(0.92)
                .contextPrecision(1.0)
                .latencyMs(1850.0)
                .contexts(java.util.List.of("Article 12: Either party may terminate this Agreement for convenience upon providing 30 days prior written notice to the other party."))
                .build());

        // Case 3: Governing Law
        samples.add(EvaluationResult.builder()
                .tenantId(systemTenant.getId())
                .caseId("LEGAL-EVAL-MOCK")
                .question("What state law governs this agreement?")
                .answer("The agreement is governed by the laws of California.")
                .groundTruth("Laws of the State of New York.")
                .faithfulness(0.0) // Hallucination mock
                .answerRelevancy(0.4)
                .contextPrecision(1.0)
                .latencyMs(2100.0)
                .contexts(java.util.List.of("Article 15: Governing Law. This Agreement shall be governed by and construed in accordance with the laws of the State of New York."))
                .build());

        // Case 4: Indemnification Scope
        samples.add(EvaluationResult.builder()
                .tenantId(systemTenant.getId())
                .caseId("LEGAL-EVAL-MOCK")
                .question("Does the provider indemnify for third-party IP claims?")
                .answer("Yes, the provider indemnifies the customer against third-party intellectual property infringement claims.")
                .groundTruth("Provider indemnifies for IP claims.")
                .faithfulness(1.0)
                .answerRelevancy(1.0)
                .contextPrecision(0.9)
                .latencyMs(3200.0)
                .contexts(java.util.List.of("Section 9: Indemnity. Provider shall defend, indemnify and hold harmless Customer from and against any losses arising out of any third party claim that the Service infringes any patent, copyright, or trademark."))
                .build());

        evaluationResultRepository.saveAll(samples);
        log.info("Seeded 4 high-quality RAG evaluation samples for Super Admin.");
    }
}
