package com.scar.model;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "rooms")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "room_type", length = 30)
@DiscriminatorValue("ROOM")
public class Room {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "room_id")
    private Long roomId;

    @Column(name = "room_name", nullable = false, length = 120)
    protected String name;

    @Column(name = "block", nullable = false, length = 80)
    protected String block;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    protected ResourceStatus status = ResourceStatus.AVAILABLE;

    @Column(name = "capacity")
    private Integer capacity;

    @Column(name = "features", length = 500)
    private String features;

    public Integer getCapacity() { return capacity; }

    public String getFeatures() { return features; }

    public void setDetails(Integer capacity, String features) {
        if (capacity != null && capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be a positive whole number.");
        }
        if (features != null && features.length() > 500) {
            throw new IllegalArgumentException("Use up to 500 characters for room features.");
        }
        this.capacity = capacity;
        this.features = features;
    }

    @OneToMany(mappedBy = "room")
    protected List<Equipment> equipmentList = new ArrayList<>();

    protected Room() {
    }

    public Room(String name, String block) {
        this.name = name;
        this.block = block;
    }

    public Long getRoomId() {
        return roomId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBlock() {
        return block;
    }

    public void setBlock(String block) {
        this.block = block;
    }

    public ResourceStatus getStatus() {
        return status;
    }

    public void setStatus(ResourceStatus status) {
        this.status = status;
    }

    public List<Equipment> getEquipmentList() {
        return List.copyOf(equipmentList);
    }
}
