package com.examplatform.user_service.dto;

import com.examplatform.user_service.entity.Role;

public class LoginResponse {

    private String token;
    private String tokenType = "Bearer";
    private Long userId;
    private Role role;
    private String firstName;
    private String lastName;

    public LoginResponse() {
    }

    public LoginResponse(String token, Long userId, Role role, String firstName, String lastName) {
        this.token = token;
        this.tokenType = "Bearer";
        this.userId = userId;
        this.role = role;
        this.firstName = firstName;
        this.lastName = lastName;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getTokenType() {
        return tokenType;
    }

    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }
}