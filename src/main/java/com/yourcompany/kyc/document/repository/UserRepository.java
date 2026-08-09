package com.yourcompany.kyc.document.repository;

import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    
    Optional<User> findByEmail(String email);
    
    Optional<User> findByAuthProfileId(String authProfileId);
    
    List<User> findByRole(Role role);
    
    boolean existsByEmail(String email);
    
    boolean existsByMobile(String mobile);
}
