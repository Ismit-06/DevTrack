package com.devtrack.dto;

import com.devtrack.enums.Role;
import com.devtrack.model.User;

public class UserProfileResponse {

    private String id;
    private String username;
    private String fullName;
    private String email;
    private Role role;

    public UserProfileResponse(String id, String username, String fullName, String email, Role role) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
    }

    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getRole()
        );
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }
}
