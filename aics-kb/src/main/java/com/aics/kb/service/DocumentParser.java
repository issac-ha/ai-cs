package com.aics.kb.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class DocumentParser {

    public String parse(Path path, String extension) throws IOException {
        return switch (extension) {
            case "txt", "md" -> Files.readString(path, StandardCharsets.UTF_8);
            case "pdf" -> parsePdf(path);
            default -> throw new IllegalArgumentException("不支持的文件类型");
        };
    }

    private String parsePdf(Path path) throws IOException {
        try (PDDocument document = Loader.loadPDF(path.toFile())) {
            return new PDFTextStripper().getText(document);
        }
    }
}
