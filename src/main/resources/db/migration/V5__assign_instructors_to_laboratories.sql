ALTER TABLE rooms
    ADD assigned_instructor_id VARCHAR(64);

ALTER TABLE rooms
    ADD CONSTRAINT fk_rooms_assigned_instructor
        FOREIGN KEY (assigned_instructor_id) REFERENCES instructors (user_id);

ALTER TABLE rooms
    ADD CONSTRAINT ck_rooms_instructor_assignment
        CHECK (assigned_instructor_id IS NULL OR room_type = 'LABORATORY');

CREATE INDEX idx_rooms_assigned_instructor
    ON rooms (assigned_instructor_id);
