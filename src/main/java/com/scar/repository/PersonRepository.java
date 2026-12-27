package com.scar.repository;

import com.scar.model.Person;
import com.scar.model.Instructor;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PersonRepository extends JpaRepository<Person, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Instructor i where i.userID = :id")
    Optional<Instructor> lockInstructor(@Param("id") String id);

    @Query("select i from Instructor i order by i.firstName, i.lastName, i.userID")
    List<Instructor> findInstructors();

    Optional<Person> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
}
