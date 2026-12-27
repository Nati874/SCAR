package com.scar.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "equipment")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "equipment_type", length = 30)
@DiscriminatorValue("EQUIPMENT")
public class Equipment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "equipment_id")
    private Long equipmentId;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "model", length = 120)
    private String model;

    @Column(name = "type", nullable = false, length = 60)
    private String type;

    @Column(name = "is_functional", nullable = false)
    private boolean isFunctional;

    @Column(name = "import_date")
    private LocalDate importDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ResourceStatus status = ResourceStatus.AVAILABLE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id")
    private Room room;

    protected Equipment() {
    }

    public Equipment(String name, String model, String type, boolean isFunctional, LocalDate importDate){
        this.name = name;
        this.model = model;
        this.type = type;
        this.isFunctional = isFunctional;
        this.importDate = importDate;
        this.status = isFunctional ? ResourceStatus.AVAILABLE : ResourceStatus.UNDER_MAINTENANCE;
    }

    public Long getEquipmentId() {
        return equipmentId;
    }

    public String getName() {
        return name;
    }

    public void updateDetails(String name, String model) {
        if (name == null || name.isBlank() || name.length() > 120 || (model != null && model.length() > 120)) {
            throw new IllegalArgumentException("Enter an equipment name and use up to 120 characters per field.");
        }
        this.name = name.strip();
        this.model = model == null ? null : model.strip();
    }

    public String getType() {
        return type;
    }

    public String getModel() {
        return model;
    }

    public boolean isFunctional() {
        return isFunctional;
    }

    public void setFunctional(boolean functional) {
        isFunctional = functional;
        if (!functional) {
            status = ResourceStatus.UNDER_MAINTENANCE;
        } else if (status == ResourceStatus.UNDER_MAINTENANCE) {
            status = ResourceStatus.AVAILABLE;
        }
    }

    public LocalDate getImportDate() {
        return importDate;
    }

    public ResourceStatus getStatus() {
        return status;
    }

    public void setStatus(ResourceStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Equipment status is required");
        }
        this.status = status;
        this.isFunctional = status != ResourceStatus.UNDER_MAINTENANCE;
    }

    public Room getRoom() {
        return room;
    }

    public void setRoom(Room room) {
        this.room = room;
    }
}
