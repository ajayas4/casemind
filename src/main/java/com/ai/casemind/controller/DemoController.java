package com.ai.casemind.controller;

import com.ai.casemind.service.DemoCleanupService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/demo")
@RequiredArgsConstructor
@Slf4j
public class DemoController {

    private final DemoCleanupService demoCleanupService;

    /**
     * Cleans up all demo-run tenants (slug prefix: apex-law-firm-) and their
     * associated users, documents, chunks, and Milvus vectors.
     * Called at the start of each live demo run to ensure a clean slate.
     */
    @DeleteMapping("/cleanup")
    public ResponseEntity<Map<String, Object>> cleanup() {
        log.info("Demo cleanup endpoint invoked");
        int removed = demoCleanupService.cleanup();
        return ResponseEntity.ok(Map.of(
                "status", "ok",
                "tenantsRemoved", removed
        ));
    }
}
