package com.ai.casemind.controller;

import com.ai.casemind.model.Document;
import com.ai.casemind.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping("/upload")
    public ResponseEntity<List<UUID>> uploadDocuments(
            @RequestParam("files") MultipartFile[] files,
            @RequestParam("caseId") String caseId) throws IOException {
        
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        List<UUID> docIds = documentService.uploadDocuments(files, caseId, username);
        
        return ResponseEntity.accepted().body(docIds);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Document> getDocumentStatus(@PathVariable UUID id) {
        return ResponseEntity.ok(documentService.getDocumentStatus(id));
    }

    @GetMapping
    public ResponseEntity<List<Document>> getDocumentsByCase(@RequestParam("caseId") String caseId) {
        return ResponseEntity.ok(documentService.getDocumentsByCase(caseId));
    }

    @GetMapping("/cases")
    public ResponseEntity<List<String>> getAllCases() {
        return ResponseEntity.ok(documentService.getAllCases());
    }
}
