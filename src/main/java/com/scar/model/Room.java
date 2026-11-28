package com.scar.model;
import jakarta.persistence.*;

@Entity
@Table(name = "rooms")
public class Room {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long roomId;
    protected String name;
    protected String block;
    protected com.scar.model.Equipment[] equipmentList;
}
