package com.sanam.roombookingsystem.service.userservice;

import com.sanam.roombookingsystem.dto.user.UpdateProfileRequest;
import com.sanam.roombookingsystem.entity.Room;
import com.sanam.roombookingsystem.entity.User;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface UserService {

    User getUserById(Long id);

    User getUserByEmail(String ownerEmail);

    User updateProfile(Long userId, UpdateProfileRequest request, MultipartFile imageFile) throws IOException;

    void changePassword(Long userId, String oldPassword, String newPassword);

    // Role management methods
    User requestRoleChange(Long userId, User.Role newRole);

    User approveRoleChange(Long userId);

    User rejectRoleChange(Long userId);

    List<User> getPendingRoleChangeRequests();

    User changeRole(Long userId, User.Role newRole);

    // Existing methods
    void deactivateUser(Long userId);

    void activateUser(Long userId);

    User uploadProfileImage(Long userId, MultipartFile image);

    void softDeleteUser(Long userId);

    void validateUserAccess(Long userId, Long targetUserId);

    // Additional validation method
    void validateRoleChange(User.Role currentRole, User.Role newRole);

    // Saved Rooms (Wishlist)
    void saveRoom(Long userId, Long roomId);

    void removeSavedRoom(Long userId, Long roomId);

    List<Room> getSavedRooms(Long userId);
}