package com.sanam.roombookingsystem.dto.user;

import com.sanam.roombookingsystem.entity.User;
import lombok.Data;

@Data
public class RoleChangeRequest {
    private User.Role newRole;
}
