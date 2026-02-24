package com.sanam.roombookingsystem.service.userservice;

import com.sanam.roombookingsystem.dto.user.UpdateProfileRequest;
import com.sanam.roombookingsystem.entity.Room;
import com.sanam.roombookingsystem.entity.User;
import com.sanam.roombookingsystem.repository.RoomRepository;
import com.sanam.roombookingsystem.repository.UserRepository;
import com.sanam.roombookingsystem.service.CloudinaryService;
import lombok.AllArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Service
@AllArgsConstructor
public class UserServiceImpl implements UserService {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private final CloudinaryService cloudinaryService;
    private final RoomRepository roomRepository;

    @Override
    public User getUserById(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));
    }

    @Override
    public User getUserByEmail(String ownerEmail) {
        System.out.println("Looking for user with email: '" + ownerEmail);
        Optional<User> user = userRepository.findByEmail(ownerEmail);
        if (user.isEmpty()) {
            System.out.println("No user found for email: " + ownerEmail);
            System.out.println("Available users in DB:");
            userRepository.findAll().forEach(u -> System.out.println(" - " + u.getEmail()));
        }
        return user.orElseThrow(() -> new RuntimeException("User not found"));
    }

    @Override
    @Transactional
    public User updateProfile(Long userId, UpdateProfileRequest request, MultipartFile imageFile) throws IOException {
        User user = getUserById(userId);

        // Update text fields using Optional
        Optional.ofNullable(request.getFirstName()).ifPresent(user::setFirstName);
        Optional.ofNullable(request.getLastName()).ifPresent(user::setLastName);
        Optional.ofNullable(request.getAddress()).ifPresent(user::setAddress);
        Optional.ofNullable(request.getCity()).ifPresent(user::setCity);
        Optional.ofNullable(request.getState()).ifPresent(user::setState);

        // Handle profile image (file upload takes priority over URL)
        String newImageUrl = null;

        if (imageFile != null && !imageFile.isEmpty()) {
            newImageUrl = cloudinaryService.uploadProfileImage(imageFile, user.getEmail());
        } else if (request.getImage() != null && !request.getImage().isBlank()) {
            newImageUrl = request.getImage().trim();
        }

        // Only update if we have a new image
        Optional.ofNullable(newImageUrl).ifPresent(user::setProfileImage);

        return userRepository.save(user);
    }

    @Override
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User user = getUserById(userId);

        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new RuntimeException("Old password doesn't match");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    @Override
    public User changeRole(Long userId, User.Role newRole) {
        User user = getUserById(userId);

        validateRoleChange(user.getRole(), newRole);

        user.setRole(newRole);
        return userRepository.save(user);
    }

    @Override
    public User requestRoleChange(Long userId, User.Role newRole) {
        User user = getUserById(userId);
        validateRoleChange(user.getRole(), newRole);
        user.requestRoleChange(newRole);
        return userRepository.save(user);
    }

    @Override
    public User approveRoleChange(Long userId) {
        User user = getUserById(userId);

        if (!user.getRoleChangeRequested()) {
            throw new RuntimeException("No pending role change for user" + userId);
        }
        user.approveRoleChange();
        return userRepository.save(user);
    }

    @Override
    public User rejectRoleChange(Long userId) {
        User user = getUserById(userId);

        if (!user.getRoleChangeRequested()) {
            throw new RuntimeException("No pending role change request for user: " + userId);
        }

        user.rejectRoleChange();
        return userRepository.save(user);
    }

    @Override
    public List<User> getPendingRoleChangeRequests() {
        return userRepository.findByRoleChangeRequestedTrue();
    }

    @Override
    public void validateRoleChange(User.Role currentRole, User.Role newRole) {
        // Only allow changes between USER and OWNER roles
        if (currentRole == newRole) {
            throw new RuntimeException("User already has the requested role: " + newRole);
        }

        // Allow switching between USER and OWNER
        boolean isValidChange = (currentRole == User.Role.USER && newRole == User.Role.OWNER) || (currentRole == User.Role.OWNER && newRole == User.Role.USER);

        if (!isValidChange) {
            throw new RuntimeException("Invalid role change from " + currentRole + " to " + newRole + ". Only changes between USER and OWNER are allowed.");
        }
    }

    @Override
    public void deactivateUser(Long userId) {
        User user = getUserById(userId);
        user.setIsActive(false);
        userRepository.save(user);
    }

    @Override
    public void activateUser(Long userId) {
        User user = getUserById(userId);
        user.setIsActive(true);
        userRepository.save(user);
    }

    @Override
    public User uploadProfileImage(Long userId, MultipartFile image) {
        User user = getUserById(userId);

        try {
            var uploadResult = cloudinaryService.uploadFile(image);
            user.setProfileImage(uploadResult.get("url"));
            return userRepository.save(user);
        } catch (Exception e) {
            throw new RuntimeException("Failed to upload image");
        }
    }

    @Override
    public void softDeleteUser(Long userId) {
        User user = getUserById(userId);
        user.setIsActive(false);
        user.setIsDeleted(true);
        userRepository.save(user);
    }

    @Override
    public void validateUserAccess(Long userId, Long targetUserId) {
        if (!userId.equals(targetUserId)) {
            throw new RuntimeException("You are not authorized to access this profile");
        }
    }

    @Override
    @Transactional
    public void saveRoom(Long userId, Long roomId) {
        User user = getUserById(userId);

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("Room not found"));

        if (user.getSavedRooms().contains(room)) {
            throw new RuntimeException("Room already saved");
        }

        user.getSavedRooms().add(room);
        userRepository.save(user);
    }

    @Override
    @Transactional
    public void removeSavedRoom(Long userId, Long roomId) {
        User user = getUserById(userId);

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("Room not found"));

        user.getSavedRooms().remove(room);
        userRepository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Room> getSavedRooms(Long userId) {
        User user = getUserById(userId);
        return user.getSavedRooms().stream().toList();
    }
}
