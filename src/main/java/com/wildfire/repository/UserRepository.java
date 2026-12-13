package com.wildfire.repository;

import com.wildfire.model.AccountStatus;
import com.wildfire.model.Role;
import com.wildfire.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link User} persistence operations.
 *
 * <p>Uses derived query methods (no custom SQL) for clarity and maintainability.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findByRole(Role role);

    List<User> findByAccountStatus(AccountStatus accountStatus);
}
