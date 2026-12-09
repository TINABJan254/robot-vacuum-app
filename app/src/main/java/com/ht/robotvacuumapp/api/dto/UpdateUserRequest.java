package com.ht.robotvacuumapp.api.dto;

public final class UpdateUserRequest {
    private final String name;
    private final String username;

    public UpdateUserRequest(String name, String username) {
        this.name = name;
        this.username = username;
    }

    public String getName() {
        return name;
    }

    public String getUsername() {
        return username;
    }
}
