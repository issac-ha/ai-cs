package com.aics.kb.service;

import com.aics.common.BizException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentChunkerTest {

    private final DocumentChunker chunker = new DocumentChunker();

    @Test
    void shouldSplitLongTextWithOverlap() {
        String text = "a".repeat(1200);

        List<String> chunks = chunker.chunk(text);

        assertEquals(3, chunks.size());
        assertEquals(500, chunks.get(0).length());
        assertEquals(chunks.get(0).substring(450), chunks.get(1).substring(0, 50));
        assertEquals(300, chunks.get(2).length());
    }

    @Test
    void shouldRejectBlankDocument() {
        BizException exception = assertThrows(BizException.class, () -> chunker.chunk(" \n\t "));

        assertTrue(exception.getMessage().contains("没有可处理的文本"));
    }
}
