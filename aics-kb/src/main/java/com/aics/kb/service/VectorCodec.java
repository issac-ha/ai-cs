package com.aics.kb.service;

public final class VectorCodec {

    private VectorCodec() {
    }

    public static String toPgVector(float[] vector) {
        StringBuilder value = new StringBuilder("[");
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) {
                value.append(',');
            }
            value.append(vector[i]);
        }
        return value.append(']').toString();
    }
}
