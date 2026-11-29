package com.scar.repository;

import com.scar.model.AccountCredential;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AccountCredentialRepository extends JpaRepository<AccountCredential, String> {
    Optional<AccountCredential> findByPerson_UserID(String userId);
}
