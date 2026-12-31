package com.householdstore.config;

import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

/**
 * Theo dõi tài khoản đang sở hữu Cart trong HTTP Session hiện tại.
 * Tránh dùng nhầm Cart của tài khoản trước khi đổi người đăng nhập.
 */
@Component
@SessionScope
public class CartSessionState {

    private String ownerUsername;

    public String getOwnerUsername() {
        return ownerUsername;
    }

    public void setOwnerUsername(String ownerUsername) {
        this.ownerUsername = ownerUsername;
    }
}