package com.scar.repository;

import com.scar.model.Equipment;
import com.scar.model.ResourceStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EquipmentRepository extends JpaRepository<Equipment, Long> {
    List<Equipment> findAllByStatus(ResourceStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT equipment FROM Equipment equipment WHERE equipment.equipmentId = :equipmentId")
    Optional<Equipment> findByIdForUpdate(@Param("equipmentId") long equipmentId);
}
