package com.yourcompany.kyc.document.controller;

import com.yourcompany.kyc.document.dto.ApiResponse;
import com.yourcompany.kyc.document.dto.UserDTO;
import com.yourcompany.kyc.document.entity.AuditLog;
import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.enums.Role;
import com.yourcompany.kyc.document.service.AuditLogService;
import com.yourcompany.kyc.document.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AdminController Tests")
class AdminControllerTest {

    @Mock
    private UserService userService;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AdminController adminController;

    private User testUser;
    private UserDTO testUserDTO;
    private AuditLog testAuditLog;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .name("Test User")
                .email("test@example.com")
                .role(Role.CUSTOMER)
                .build();

        testUserDTO = UserDTO.builder()
                .name("Test User")
                .email("test@example.com")
                .role(Role.CUSTOMER)
                .build();

        testAuditLog = AuditLog.builder()
                .id(1L)
                .actionType("CREATE")
                .performedBy(testUser)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Nested
    @DisplayName("User Management Tests")
    class UserManagementTests {

        @Test
        @DisplayName("Should create user successfully")
        void shouldCreateUserSuccessfully() throws Exception {
            when(userService.createUser(any(UserDTO.class)))
                    .thenReturn(CompletableFuture.completedFuture(testUser));

            CompletableFuture<ResponseEntity<ApiResponse<User>>> result =
                    adminController.createUser(testUserDTO);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(testUser, result.get().getBody().getData());
            assertEquals("User created successfully", result.get().getBody().getMessage());
            verify(userService, times(1)).createUser(any(UserDTO.class));
        }

        @Test
        @DisplayName("Should get all users successfully")
        void shouldGetAllUsersSuccessfully() throws Exception {
            List<User> users = Arrays.asList(testUser);
            when(userService.getAllUsers())
                    .thenReturn(CompletableFuture.completedFuture(users));

            CompletableFuture<ResponseEntity<ApiResponse<List<User>>>> result =
                    adminController.getAllUsers();

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(1, result.get().getBody().getData().size());
            verify(userService, times(1)).getAllUsers();
        }

        @Test
        @DisplayName("Should get user by ID successfully")
        void shouldGetUserByIdSuccessfully() throws Exception {
            when(userService.getUserById(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(testUser));

            CompletableFuture<ResponseEntity<ApiResponse<User>>> result =
                    adminController.getUserById(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(testUser, result.get().getBody().getData());
            verify(userService, times(1)).getUserById(1L);
        }

        @Test
        @DisplayName("Should get users by role successfully")
        void shouldGetUsersByRoleSuccessfully() throws Exception {
            List<User> users = Arrays.asList(testUser);
            when(userService.getUsersByRole(any(Role.class)))
                    .thenReturn(CompletableFuture.completedFuture(users));

            CompletableFuture<ResponseEntity<ApiResponse<List<User>>>> result =
                    adminController.getUsersByRole(Role.CUSTOMER);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(1, result.get().getBody().getData().size());
            verify(userService, times(1)).getUsersByRole(Role.CUSTOMER);
        }

        @Test
        @DisplayName("Should update user successfully")
        void shouldUpdateUserSuccessfully() throws Exception {
            when(userService.updateUser(anyLong(), any(UserDTO.class)))
                    .thenReturn(CompletableFuture.completedFuture(testUser));

            CompletableFuture<ResponseEntity<ApiResponse<User>>> result =
                    adminController.updateUser(1L, testUserDTO);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(testUser, result.get().getBody().getData());
            assertEquals("User updated successfully", result.get().getBody().getMessage());
            verify(userService, times(1)).updateUser(1L, testUserDTO);
        }

        @Test
        @DisplayName("Should delete user successfully")
        void shouldDeleteUserSuccessfully() throws Exception {
            when(userService.deleteUser(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(null));

            CompletableFuture<ResponseEntity<ApiResponse<Void>>> result =
                    adminController.deleteUser(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals("User deleted successfully", result.get().getBody().getMessage());
            verify(userService, times(1)).deleteUser(1L);
        }
    }

    @Nested
    @DisplayName("Audit Log Tests")
    class AuditLogTests {

        @Test
        @DisplayName("Should get all audit logs successfully")
        void shouldGetAllAuditLogsSuccessfully() throws Exception {
            List<AuditLog> logs = Arrays.asList(testAuditLog);
            when(auditLogService.getAllAuditLogs())
                    .thenReturn(CompletableFuture.completedFuture(logs));

            CompletableFuture<ResponseEntity<ApiResponse<List<AuditLog>>>> result =
                    adminController.getAllAuditLogs();

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(1, result.get().getBody().getData().size());
            verify(auditLogService, times(1)).getAllAuditLogs();
        }

        @Test
        @DisplayName("Should get audit logs by verification ID successfully")
        void shouldGetAuditLogsByVerificationIdSuccessfully() throws Exception {
            List<AuditLog> logs = Arrays.asList(testAuditLog);
            when(auditLogService.getAuditLogsByVerificationId(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(logs));

            CompletableFuture<ResponseEntity<ApiResponse<List<AuditLog>>>> result =
                    adminController.getAuditLogsByVerification(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(1, result.get().getBody().getData().size());
            verify(auditLogService, times(1)).getAuditLogsByVerificationId(1L);
        }

        @Test
        @DisplayName("Should get audit logs by user ID successfully")
        void shouldGetAuditLogsByUserIdSuccessfully() throws Exception {
            List<AuditLog> logs = Arrays.asList(testAuditLog);
            when(auditLogService.getAuditLogsByUserId(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(logs));

            CompletableFuture<ResponseEntity<ApiResponse<List<AuditLog>>>> result =
                    adminController.getAuditLogsByUser(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(1, result.get().getBody().getData().size());
            verify(auditLogService, times(1)).getAuditLogsByUserId(1L);
        }

        @Test
        @DisplayName("Should get audit logs by action type successfully")
        void shouldGetAuditLogsByActionTypeSuccessfully() throws Exception {
            List<AuditLog> logs = Arrays.asList(testAuditLog);
            when(auditLogService.getAuditLogsByActionType(anyString()))
                    .thenReturn(CompletableFuture.completedFuture(logs));

            CompletableFuture<ResponseEntity<ApiResponse<List<AuditLog>>>> result =
                    adminController.getAuditLogsByAction("CREATE");

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(1, result.get().getBody().getData().size());
            verify(auditLogService, times(1)).getAuditLogsByActionType("CREATE");
        }

        @Test
        @DisplayName("Should get audit logs by date range successfully")
        void shouldGetAuditLogsByDateRangeSuccessfully() throws Exception {
            List<AuditLog> logs = Arrays.asList(testAuditLog);
            LocalDateTime startDate = LocalDateTime.now().minusDays(7);
            LocalDateTime endDate = LocalDateTime.now();

            when(auditLogService.getAuditLogsByDateRange(any(LocalDateTime.class), any(LocalDateTime.class)))
                    .thenReturn(CompletableFuture.completedFuture(logs));

            CompletableFuture<ResponseEntity<ApiResponse<List<AuditLog>>>> result =
                    adminController.getAuditLogsByDateRange(startDate, endDate);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(1, result.get().getBody().getData().size());
            verify(auditLogService, times(1)).getAuditLogsByDateRange(startDate, endDate);
        }

        @Test
        @DisplayName("Should handle empty audit logs list")
        void shouldHandleEmptyAuditLogsList() throws Exception {
            when(auditLogService.getAllAuditLogs())
                    .thenReturn(CompletableFuture.completedFuture(Arrays.asList()));

            CompletableFuture<ResponseEntity<ApiResponse<List<AuditLog>>>> result =
                    adminController.getAllAuditLogs();

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertTrue(result.get().getBody().getData().isEmpty());
            verify(auditLogService, times(1)).getAllAuditLogs();
        }
    }
}
