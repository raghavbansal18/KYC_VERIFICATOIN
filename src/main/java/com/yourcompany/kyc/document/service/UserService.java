package com.yourcompany.kyc.document.service;

import com.yourcompany.kyc.document.dto.UserDTO;
import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.enums.Role;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface UserService {
    
    CompletableFuture<User> createUser(UserDTO dto);
    
    CompletableFuture<User> getUserById(Long userId);
    
    CompletableFuture<User> getUserByEmail(String email);
    
    CompletableFuture<User> getUserByAuthProfileId(String authProfileId);
    
    CompletableFuture<List<User>> getUsersByRole(Role role);
    
    CompletableFuture<List<User>> getAllUsers();
    
    CompletableFuture<User> updateUser(Long userId, UserDTO dto);
    
    CompletableFuture<Void> deleteUser(Long userId);
}
