package com.scar.repository;

import com.scar.model.ResourceStatus;
import com.scar.model.Room;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomRepository extends JpaRepository<Room, Long> {
    List<Room> findAllByStatus(ResourceStatus status);
}
