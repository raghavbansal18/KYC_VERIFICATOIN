package com.yourcompany.kyc.document.service;

import com.yourcompany.kyc.document.dto.UserDTO;
import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.enums.Role;
import com.yourcompany.kyc.document.exception.ConflictException;
import com.yourcompany.kyc.document.exception.NotFoundException;
import com.yourcompany.kyc.document.repository.UserRepository;
import com.yourcompany.kyc.document.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    
    @Mock
    private UserRepository userRepository;
    
    @InjectMocks
    private UserServiceImpl userService;
    
    private User user;
    private UserDTO userDTO;
    
    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(1L)
                .name("Test User")
                .email("test@example.com")
                .mobile("1234567890")
                .role(Role.CUSTOMER)
                .authProfileId("auth123")
                .build();
        
        userDTO = UserDTO.builder()
                .name("Test User")
                .email("test@example.com")
                .mobile("1234567890")
                .role(Role.CUSTOMER)
                .authProfileId("auth123")
                .build();
    }
    
    @Nested
    @DisplayName("Create User Tests")
    class CreateUserTests {
        
        @Test
        @DisplayName("Create user successfully")
        void createUserSuccessfully() throws Exception {
            // Arrange
            when(userRepository.existsByEmail(userDTO.getEmail())).thenReturn(false);
            when(userRepository.existsByMobile(userDTO.getMobile())).thenReturn(false);
            when(userRepository.save(any(User.class))).thenReturn(user);
            
            // Act
            CompletableFuture<User> result = userService.createUser(userDTO);
            
            // Assert
            assertNotNull(result.get());
            assertEquals(user.getEmail(), result.get().getEmail());
            verify(userRepository, times(1)).save(any(User.class));
        }
        
        @Test
        @DisplayName("Create user with duplicate email throws exception")
        void createUserWithDuplicateEmail() {
            // Arrange
            when(userRepository.existsByEmail(userDTO.getEmail())).thenReturn(true);
            
            // Act & Assert
            assertThrows(ConflictException.class, () -> userService.createUser(userDTO).get());
        }
        
        @Test
        @DisplayName("Create user with duplicate mobile throws exception")
        void createUserWithDuplicateMobile() {
            // Arrange
            when(userRepository.existsByEmail(userDTO.getEmail())).thenReturn(false);
            when(userRepository.existsByMobile(userDTO.getMobile())).thenReturn(true);
            
            // Act & Assert
            assertThrows(ConflictException.class, () -> userService.createUser(userDTO).get());
        }
    }
    
    @Nested
    @DisplayName("Get User Tests")
    class GetUserTests {
        
        @Test
        @DisplayName("Get user by ID successfully")
        void getUserByIdSuccessfully() throws Exception {
            // Arrange
            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
            
            // Act
            CompletableFuture<User> result = userService.getUserById(user.getId());
            
            // Assert
            assertNotNull(result.get());
            assertEquals(user.getId(), result.get().getId());
        }
        
        @Test
        @DisplayName("Get user by ID not found throws exception")
        void getUserByIdNotFound() {
            // Arrange
            when(userRepository.findById(user.getId())).thenReturn(Optional.empty());
            
            // Act & Assert
            assertThrows(NotFoundException.class, () -> userService.getUserById(user.getId()).get());
        }
        
        @Test
        @DisplayName("Get user by email successfully")
        void getUserByEmailSuccessfully() throws Exception {
            // Arrange
            when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
            
            // Act
            CompletableFuture<User> result = userService.getUserByEmail(user.getEmail());
            
            // Assert
            assertNotNull(result.get());
            assertEquals(user.getEmail(), result.get().getEmail());
        }
        
        @Test
        @DisplayName("Get user by email not found throws exception")
        void getUserByEmailNotFound() {
            // Arrange
            when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.empty());
            
            // Act & Assert
            assertThrows(NotFoundException.class, () -> userService.getUserByEmail(user.getEmail()).get());
        }
        
        @Test
        @DisplayName("Get user by authProfileId successfully")
        void getUserByAuthProfileIdSuccessfully() throws Exception {
            // Arrange
            when(userRepository.findByAuthProfileId(user.getAuthProfileId())).thenReturn(Optional.of(user));
            
            // Act
            CompletableFuture<User> result = userService.getUserByAuthProfileId(user.getAuthProfileId());
            
            // Assert
            assertNotNull(result.get());
            assertEquals(user.getAuthProfileId(), result.get().getAuthProfileId());
        }
        
        @Test
        @DisplayName("Get users by role successfully")
        void getUsersByRoleSuccessfully() throws Exception {
            // Arrange
            when(userRepository.findByRole(Role.CUSTOMER)).thenReturn(List.of(user));
            
            // Act
            CompletableFuture<List<User>> result = userService.getUsersByRole(Role.CUSTOMER);
            
            // Assert
            assertNotNull(result.get());
            assertEquals(1, result.get().size());
        }
        
        @Test
        @DisplayName("Get all users successfully")
        void getAllUsersSuccessfully() throws Exception {
            // Arrange
            when(userRepository.findAll()).thenReturn(List.of(user));
            
            // Act
            CompletableFuture<List<User>> result = userService.getAllUsers();
            
            // Assert
            assertNotNull(result.get());
            assertEquals(1, result.get().size());
        }
    }
    
    @Nested
    @DisplayName("Update User Tests")
    class UpdateUserTests {
        
        @Test
        @DisplayName("Update user successfully")
        void updateUserSuccessfully() throws Exception {
            // Arrange
            UserDTO updateDTO = UserDTO.builder()
                    .name("Updated Name")
                    .email("updated@example.com")
                    .build();
            
            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
            when(userRepository.existsByEmail(updateDTO.getEmail())).thenReturn(false);
            when(userRepository.save(any(User.class))).thenReturn(user);
            
            // Act
            CompletableFuture<User> result = userService.updateUser(user.getId(), updateDTO);
            
            // Assert
            assertNotNull(result.get());
            verify(userRepository, times(1)).save(any(User.class));
        }
        
        @Test
        @DisplayName("Update user with duplicate email throws exception")
        void updateUserWithDuplicateEmail() {
            // Arrange
            UserDTO updateDTO = UserDTO.builder()
                    .email("duplicate@example.com")
                    .build();
            
            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
            when(userRepository.existsByEmail(updateDTO.getEmail())).thenReturn(true);
            
            // Act & Assert
            assertThrows(ConflictException.class, () -> 
                    userService.updateUser(user.getId(), updateDTO).get());
        }
        
        @Test
        @DisplayName("Update user not found throws exception")
        void updateUserNotFound() {
            // Arrange
            when(userRepository.findById(user.getId())).thenReturn(Optional.empty());
            
            // Act & Assert
            assertThrows(NotFoundException.class, () -> 
                    userService.updateUser(user.getId(), userDTO).get());
        }
    }
    
    @Nested
    @DisplayName("Delete User Tests")
    class DeleteUserTests {
        
        @Test
        @DisplayName("Delete user successfully")
        void deleteUserSuccessfully() throws Exception {
            // Arrange
            when(userRepository.existsById(user.getId())).thenReturn(true);
            doNothing().when(userRepository).deleteById(user.getId());
            
            // Act
            CompletableFuture<Void> result = userService.deleteUser(user.getId());
            
            // Assert
            assertNull(result.get());
            verify(userRepository, times(1)).deleteById(user.getId());
        }
        
        @Test
        @DisplayName("Delete user not found throws exception")
        void deleteUserNotFound() {
            // Arrange
            when(userRepository.existsById(user.getId())).thenReturn(false);
            
            // Act & Assert
            assertThrows(NotFoundException.class, () -> userService.deleteUser(user.getId()).get());
        }
    }
}

