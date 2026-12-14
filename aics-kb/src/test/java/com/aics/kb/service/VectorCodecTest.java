package com.aics.kb.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VectorCodecTest {

    @Test
    void shouldEncodeVectorForPostgres() {
        assertEquals("[1.0,0.5,-2.0]", VectorCodec.toPgVector(new float[]{1, 0.5f, -2}));
    }
}
