package com.scar.repository;

import com.scar.model.AccountCredential;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface AccountCredentialRepository extends JpaRepository<AccountCredential, String> {
    interface State {
        String getUserId();
        boolean getTemporary();
    }

    @Query("select c.userId as userId, c.mustChangePassword as temporary from AccountCredential c")
    List<State> states();

    Optional<AccountCredential> findByPerson_UserID(String userId);
}
