package com.ai.casemind.service;

import com.ai.casemind.model.Chunk;
import com.ai.casemind.model.Document;
import com.ai.casemind.model.DocumentElement;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class ChunkingService {

    private static final int CHUNK_SIZE_TOKENS = 600; // Aim for 500-800
    private static final int CHUNK_OVERLAP_TOKENS = 100;
    private static final double CHARS_PER_TOKEN = 4.0; // Approximation

    public List<Chunk> createChunks(Document doc, List<DocumentElement> elements) {
        log.info("Chunking {} elements for document: {}", elements.size(), doc.getOriginalFilename());
        List<Chunk> chunks = new ArrayList<>();
        int order = 0;

        for (DocumentElement element : elements) {
            if ("TEXT".equals(element.getType())) {
                List<String> textChunks = splitText(element.getContent());
                for (String text : textChunks) {
                    chunks.add(createChunkEntity(doc, text, "TEXT", element.getPage(), order++));
                }
            } else if ("TABLE".equals(element.getType())) {
                List<String> tableRows = processTable(element.getContent());
                for (String rowText : tableRows) {
                    chunks.add(createChunkEntity(doc, rowText, "TABLE", element.getPage(), order++));
                }
            }
        }
        log.info("Generated {} chunks for document: {}", chunks.size(), doc.getOriginalFilename());
        return chunks;
    }

    private List<String> splitText(String text) {
        List<String> result = new ArrayList<>();
        if (text == null || text.isBlank()) return result;

        int chunkSizeChars = (int) (CHUNK_SIZE_TOKENS * CHARS_PER_TOKEN);
        int overlapChars = (int) (CHUNK_OVERLAP_TOKENS * CHARS_PER_TOKEN);
        
        int start = 0;
        int length = text.length();

        while (start < length) {
            int end = Math.min(start + chunkSizeChars, length);
            
            // Try to end at a sentence or space
            if (end < length) {
                int lastSpace = text.lastIndexOf(' ', end);
                if (lastSpace > start + chunkSizeChars / 2) {
                    end = lastSpace;
                }
            }

            result.add(text.substring(start, end).trim());
            start += (chunkSizeChars - overlapChars);
            if (start >= length) break;
        }
        return result;
    }

    private List<String> processTable(String tableContent) {
        List<String> rows = new ArrayList<>();
        String[] lines = tableContent.split("\n");
        for (String line : lines) {
            if (line.startsWith("Row: ")) {
                String cleanRow = line.substring(5).replace(" | ", ", ").trim();
                if (cleanRow.endsWith(",")) cleanRow = cleanRow.substring(0, cleanRow.length() - 1);
                
                // Convert to a more natural sentence
                rows.add(cleanRow);
            }
        }
        return rows;
    }

    private Chunk createChunkEntity(Document doc, String content, String type, int page, int order) {
        return Chunk.builder()
                .tenantId(doc.getTenantId())
                .caseId(doc.getCaseId())
                .documentId(doc.getId())
                .content(content)
                .chunkType(type)
                .pageNumber(page)
                .chunkOrder(order)
                .build();
    }
}
