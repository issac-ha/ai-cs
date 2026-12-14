package com.aics.kb.service;

import com.aics.common.BizException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class DocumentChunker {

    private static final int CHUNK_SIZE = 500;
    private static final int OVERLAP = 50;

    public List<String> chunk(String text) {
        String normalized = text.replace("\r\n", "\n").replaceAll("[ \t]+", " ").trim();
        if (normalized.isEmpty()) {
            throw new BizException("文档中没有可处理的文本");
        }

        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < normalized.length()) {
            int end = Math.min(start + CHUNK_SIZE, normalized.length());
            chunks.add(normalized.substring(start, end));
            if (end == normalized.length()) {
                break;
            }
            start = end - OVERLAP;
        }
        return chunks;
    }
}
