package com.aics.common;

import java.io.Serializable;

public record LoginUser(Long userId, Long enterpriseId, String username, String role)
        implements Serializable {

    private static final long serialVersionUID = 1L;
}
