package com.eriksgda.letterrip.model.user;

import lombok.Getter;

@Getter
public enum UserRoles {
    USER("user");

    private String role;

    UserRoles(String role){
        this.role = role;
    }

}
