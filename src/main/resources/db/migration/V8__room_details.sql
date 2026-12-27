ALTER TABLE rooms ADD capacity INTEGER CHECK (capacity > 0);
ALTER TABLE rooms ADD features VARCHAR(500);
