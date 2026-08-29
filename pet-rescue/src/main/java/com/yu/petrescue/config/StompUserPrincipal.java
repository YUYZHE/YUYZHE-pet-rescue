package com.yu.petrescue.config;

import java.security.Principal;

/**
 * STOMP连接用户身份。
 */
public class StompUserPrincipal implements Principal {

    private final String name;

    public StompUserPrincipal(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }
}
