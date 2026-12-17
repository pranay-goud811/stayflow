package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    List<User> findByEmail(String email);
    List<User> findByEmailAndPropertyType(String email, String propertyType);
    Optional<User> findByHostelUniqueId(String hostelUniqueId);
}