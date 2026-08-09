package com.yourcompany.kyc.document.config;

import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.enums.Role;
import com.yourcompany.kyc.document.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DataLoader Tests")
class DataLoaderTest {

    @Mock
    private UserRepository userRepository;

    private DataLoader dataLoader;

    @BeforeEach
    void setUp() {
        dataLoader = new DataLoader(userRepository);
    }

    @Test
    @DisplayName("Should load test data and create new users")
    void shouldLoadTestDataAndCreateNewUsers() {
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());
        when(userRepository.findByAuthProfileId(anyString())).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return user;
        });

        dataLoader.run();

        verify(userRepository, times(6)).save(any(User.class));
    }

    @Test
    @DisplayName("Should not create users if they already exist by email")
    void shouldNotCreateUsersIfExistByEmail() {
        User existingUser = User.builder()
                .id(1L)
                .email("admin@kyc.com")
                .role(Role.ADMIN)
                .build();

        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(existingUser));

        dataLoader.run();

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Should not create users if they already exist by authProfileId")
    void shouldNotCreateUsersIfExistByAuthProfileId() {
        User existingUser = User.builder()
                .id(1L)
                .authProfileId("admin-auth-001")
                .role(Role.ADMIN)
                .build();

        when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());
        when(userRepository.findByAuthProfileId(anyString())).thenReturn(Optional.of(existingUser));

        dataLoader.run();

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Should create admin user")
    void shouldCreateAdminUser() {
        when(userRepository.findByEmail("admin@kyc.com")).thenReturn(Optional.empty());
        when(userRepository.findByAuthProfileId("admin-auth-001")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return user;
        });

        when(userRepository.findByEmail(argThat(email -> !email.equals("admin@kyc.com")))).thenReturn(Optional.of(new User()));
        when(userRepository.findByAuthProfileId(argThat(id -> !id.equals("admin-auth-001")))).thenReturn(Optional.of(new User()));

        dataLoader.run();

        verify(userRepository, atLeastOnce()).save(argThat(user -> 
            user.getEmail().equals("admin@kyc.com") && user.getRole() == Role.ADMIN
        ));
    }

    @Test
    @DisplayName("Should create requestor user")
    void shouldCreateRequestorUser() {
        when(userRepository.findByEmail("requestor@kyc.com")).thenReturn(Optional.empty());
        when(userRepository.findByAuthProfileId("requestor-auth-001")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(2L);
            return user;
        });

        when(userRepository.findByEmail(argThat(email -> !email.equals("requestor@kyc.com")))).thenReturn(Optional.of(new User()));
        when(userRepository.findByAuthProfileId(argThat(id -> !id.equals("requestor-auth-001")))).thenReturn(Optional.of(new User()));

        dataLoader.run();

        verify(userRepository, atLeastOnce()).save(argThat(user -> 
            user.getEmail().equals("requestor@kyc.com") && user.getRole() == Role.VERIFICATION_REQUESTOR
        ));
    }

    @Test
    @DisplayName("Should create officer users")
    void shouldCreateOfficerUsers() {
        when(userRepository.findByEmail(startsWith("officer"))).thenReturn(Optional.empty());
        when(userRepository.findByAuthProfileId(startsWith("officer"))).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(3L);
            return user;
        });

        when(userRepository.findByEmail(argThat(email -> !email.startsWith("officer")))).thenReturn(Optional.of(new User()));
        when(userRepository.findByAuthProfileId(argThat(id -> !id.startsWith("officer")))).thenReturn(Optional.of(new User()));

        dataLoader.run();

        verify(userRepository, atLeast(2)).save(argThat(user -> 
            user.getRole() == Role.VERIFICATION_OFFICER
        ));
    }

    @Test
    @DisplayName("Should create customer users")
    void shouldCreateCustomerUsers() {
        when(userRepository.findByEmail(startsWith("customer"))).thenReturn(Optional.empty());
        when(userRepository.findByAuthProfileId(startsWith("customer"))).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(5L);
            return user;
        });

        when(userRepository.findByEmail(argThat(email -> !email.startsWith("customer")))).thenReturn(Optional.of(new User()));
        when(userRepository.findByAuthProfileId(argThat(id -> !id.startsWith("customer")))).thenReturn(Optional.of(new User()));

        dataLoader.run();

        verify(userRepository, atLeast(2)).save(argThat(user -> 
            user.getRole() == Role.CUSTOMER
        ));
    }

    private static String startsWith(String prefix) {
        return argThat(str -> str != null && str.startsWith(prefix));
    }
}
