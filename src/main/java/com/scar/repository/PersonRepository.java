package com.scar.repository;

import com.scar.model.Person;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PersonRepository extends JpaRepository<Person, String> {
    Optional<Person> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
}
