package com.evento.repository;

import com.evento.model.User;
import com.evento.model.Types.Role;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User,Long> {
    Optional<User> findByEmail(String email);
    boolean existsByRole(Role role);
}
