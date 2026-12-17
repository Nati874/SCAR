ALTER TABLE people
    ADD CONSTRAINT ck_people_person_type
    CHECK (person_type IN ('STUDENT', 'INSTRUCTOR', 'ADMIN'));

ALTER TABLE rooms
    ADD CONSTRAINT ck_rooms_room_type
    CHECK (room_type IN ('ROOM', 'LECTURE_ROOM', 'LABORATORY'));

ALTER TABLE rooms
    ADD CONSTRAINT ck_rooms_status
    CHECK (status IN ('AVAILABLE', 'OCCUPIED', 'UNDER_MAINTENANCE'));

ALTER TABLE equipment
    ADD CONSTRAINT ck_equipment_type
    CHECK (equipment_type IN ('EQUIPMENT', 'COMPUTER'));

ALTER TABLE equipment
    ADD CONSTRAINT ck_equipment_status
    CHECK (status IN ('AVAILABLE', 'OCCUPIED', 'UNDER_MAINTENANCE'));

CREATE INDEX idx_rooms_status ON rooms (status);
CREATE INDEX idx_equipment_room_id ON equipment (room_id);
