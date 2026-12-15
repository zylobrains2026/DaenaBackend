package com.daena.backend.dto;

import java.util.Set;
import java.util.UUID;

public class LoginResponse {

    private UUID id;
    private String token;
    private String type = "Bearer";
    private String email;
    private String firstName;
    private String lastName;
    private Set<String> roles;

    public LoginResponse() {
    }

    public LoginResponse(UUID id, String token, String type, String email, String firstName,
                        String lastName, Set<String> roles) {
        this.id = id;
        this.token = token;
        this.type = type;
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.roles = roles;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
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

    public Set<String> getRoles() {
        return roles;
    }

    public void setRoles(Set<String> roles) {
        this.roles = roles;
    }
}
