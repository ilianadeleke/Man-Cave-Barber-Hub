package com.mancave.barberhub.customers.dataaccesslayer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;


public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {

    Optional<UserAccount> findByAuth0UserId(String auth0UserId);

    boolean existsByEmail(String email);

    Optional<UserAccount> findByEmail(String email);


    List<UserAccount> findAllByRole(UserRoleEnum role);

    Optional<UserAccount> findByLinkedProfileIdAndRole(UUID linkedProfileId, UserRoleEnum role);
}
