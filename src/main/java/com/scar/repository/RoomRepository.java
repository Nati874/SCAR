package com.scar.repository;

import com.scar.model.ResourceStatus;
import com.scar.model.Room;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {
    @Query("select count(l) from Laboratory l where l.assignedInstructor.userID = :id")
    long countAssignedLabs(@Param("id") String id);

    List<Room> findAllByStatus(ResourceStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT room FROM Room room WHERE room.roomId = :roomId")
    Optional<Room> findByIdForUpdate(@Param("roomId") long roomId);
}
