package com.ai.casemind.service;

import com.ai.casemind.model.DocumentElement;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import technology.tabula.ObjectExtractor;
import technology.tabula.Page;
import technology.tabula.RectangularTextContainer;
import technology.tabula.Table;
import technology.tabula.extractors.BasicExtractionAlgorithm;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PdfExtractionService {

    /**
     * Extracts text from each page of the PDF, split into paragraphs.
     * Uses PDFBox 2.x (PDDocument.load).
     */
    public List<DocumentElement> extractText(byte[] bytes) {
        List<DocumentElement> elements = new ArrayList<>();

        try (PDDocument document = PDDocument.load(bytes)) {

            PDFTextStripper stripper = new PDFTextStripper();
            int order = 0;

            for (int page = 1; page <= document.getNumberOfPages(); page++) {

                stripper.setStartPage(page);
                stripper.setEndPage(page);

                String text = stripper.getText(document);
                String[] paragraphs = text.split("\\n\\n");

                for (String para : paragraphs) {
                    if (para.trim().isEmpty()) continue;
                    elements.add(new DocumentElement("TEXT", para.trim(), page, order++));
                }
            }

        } catch (Exception e) {
            throw new RuntimeException("PDF text extraction failed", e);
        }

        return elements;
    }

    /**
     * Extracts tables from each page using Tabula-java.
     * Each table row is formatted as: "Row: cell1 | cell2 | ..."
     * Uses PDFBox 2.x (PDDocument.load).
     */
    public List<DocumentElement> extractTables(byte[] bytes) {
        List<DocumentElement> elements = new ArrayList<>();

        try (PDDocument document = PDDocument.load(bytes);
             ObjectExtractor extractor = new ObjectExtractor(document)) {

            BasicExtractionAlgorithm algorithm = new BasicExtractionAlgorithm();
            int order = 0;

            for (int page = 1; page <= document.getNumberOfPages(); page++) {

                Page pdfPage = extractor.extract(page);
                List<Table> tables = algorithm.extract(pdfPage);

                for (Table table : tables) {

                    StringBuilder tableText = new StringBuilder();

                    for (List<RectangularTextContainer> row : table.getRows()) {
                        tableText.append("Row: ");
                        for (RectangularTextContainer cell : row) {
                            tableText.append(cell.getText()).append(" | ");
                        }
                        tableText.append("\n");
                    }

                    String content = tableText.toString().trim();
                    if (!content.isBlank()) {
                        elements.add(new DocumentElement("TABLE", content, page, order++));
                    }
                }
            }

        } catch (Exception e) {
            throw new RuntimeException("Table extraction failed", e);
        }

        return elements;
    }
}
