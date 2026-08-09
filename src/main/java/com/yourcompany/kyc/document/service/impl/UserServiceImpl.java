package com.yourcompany.kyc.document.service.impl;

import com.yourcompany.kyc.document.dto.UserDTO;
import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.enums.Role;
import com.yourcompany.kyc.document.exception.ConflictException;
import com.yourcompany.kyc.document.exception.NotFoundException;
import com.yourcompany.kyc.document.repository.UserRepository;
import com.yourcompany.kyc.document.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class UserServiceImpl implements UserService {
    
    private final UserRepository userRepository;
    
    @Override
    @Async
    public CompletableFuture<User> createUser(UserDTO dto) {
        log.info("Creating user with email: {}", dto.getEmail());
        
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new ConflictException(String.format(
                "Email '%s' is already registered. Please use a different email address or login with existing account.",
                dto.getEmail()));
        }
        
        if (dto.getMobile() != null && userRepository.existsByMobile(dto.getMobile())) {
            throw new ConflictException(String.format(
                "Mobile number '%s' is already registered. Please use a different number or login with existing account.",
                dto.getMobile()));
        }
        
        User user = User.builder()
                .authProfileId(dto.getAuthProfileId())
                .name(dto.getName())
                .email(dto.getEmail())
                .mobile(dto.getMobile())
                .role(dto.getRole())
                .build();
        
        User savedUser = userRepository.save(user);
        log.info("User created successfully with ID: {}", savedUser.getId());
        
        return CompletableFuture.completedFuture(savedUser);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<User> getUserById(Long userId) {
        log.debug("Fetching user by ID: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found with ID: " + userId));
        return CompletableFuture.completedFuture(user);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<User> getUserByEmail(String email) {
        log.debug("Fetching user by email: {}", email);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found with email: " + email));
        return CompletableFuture.completedFuture(user);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<User> getUserByAuthProfileId(String authProfileId) {
        log.debug("Fetching user by authProfileId: {}", authProfileId);
        User user = userRepository.findByAuthProfileId(authProfileId)
                .orElseThrow(() -> new NotFoundException("User not found with authProfileId: " + authProfileId));
        return CompletableFuture.completedFuture(user);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<List<User>> getUsersByRole(Role role) {
        log.debug("Fetching users by role: {}", role);
        List<User> users = userRepository.findByRole(role);
        return CompletableFuture.completedFuture(users);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<List<User>> getAllUsers() {
        log.debug("Fetching all users");
        List<User> users = userRepository.findAll();
        return CompletableFuture.completedFuture(users);
    }
    
    @Override
    @Async
    public CompletableFuture<User> updateUser(Long userId, UserDTO dto) {
        log.info("Updating user with ID: {}", userId);
        
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found with ID: " + userId));
        
        // Check for email conflict (if email is being changed)
        if (dto.getEmail() != null && !dto.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(dto.getEmail())) {
                throw new ConflictException("User with email " + dto.getEmail() + " already exists");
            }
            user.setEmail(dto.getEmail());
        }
        
        // Check for mobile conflict (if mobile is being changed)
        if (dto.getMobile() != null && !dto.getMobile().equals(user.getMobile())) {
            if (userRepository.existsByMobile(dto.getMobile())) {
                throw new ConflictException("User with mobile " + dto.getMobile() + " already exists");
            }
            user.setMobile(dto.getMobile());
        }
        
        if (dto.getName() != null) {
            user.setName(dto.getName());
        }
        
        if (dto.getRole() != null) {
            user.setRole(dto.getRole());
        }
        
        User updatedUser = userRepository.save(user);
        log.info("User updated successfully with ID: {}", updatedUser.getId());
        
        return CompletableFuture.completedFuture(updatedUser);
    }
    
    @Override
    @Async
    public CompletableFuture<Void> deleteUser(Long userId) {
        log.info("Deleting user with ID: {}", userId);
        
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException("User not found with ID: " + userId);
        }
        
        userRepository.deleteById(userId);
        log.info("User deleted successfully with ID: {}", userId);
        
        return CompletableFuture.completedFuture(null);
    }
}
