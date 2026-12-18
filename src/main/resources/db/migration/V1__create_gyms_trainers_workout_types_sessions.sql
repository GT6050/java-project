CREATE TABLE gyms (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(100) NOT NULL,
    max_capacity INTEGER NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_gyms_max_capacity CHECK (max_capacity > 0)
);

CREATE TABLE workout_types (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    level VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_workout_types_name UNIQUE (name),
    CONSTRAINT ck_workout_types_level CHECK (level IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED'))
);

CREATE TABLE trainers (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL,
    bio VARCHAR(1000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_trainers_email UNIQUE (email)
);

CREATE TABLE trainer_workout_types (
    trainer_id BIGINT NOT NULL,
    workout_type_id BIGINT NOT NULL,
    PRIMARY KEY (trainer_id, workout_type_id),
    CONSTRAINT fk_trainer_workout_types_trainer FOREIGN KEY (trainer_id) REFERENCES trainers (id),
    CONSTRAINT fk_trainer_workout_types_workout_type FOREIGN KEY (workout_type_id) REFERENCES workout_types (id)
);

CREATE TABLE training_sessions (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    gym_id BIGINT NOT NULL,
    trainer_id BIGINT NOT NULL,
    workout_type_id BIGINT NOT NULL,
    starts_at TIMESTAMP NOT NULL,
    ends_at TIMESTAMP NOT NULL,
    capacity INTEGER NOT NULL,
    available_spots INTEGER NOT NULL,
    status VARCHAR(20) NOT NULL,
    version BIGINT DEFAULT 0 NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_training_sessions_gym FOREIGN KEY (gym_id) REFERENCES gyms (id),
    CONSTRAINT fk_training_sessions_trainer FOREIGN KEY (trainer_id) REFERENCES trainers (id),
    CONSTRAINT fk_training_sessions_workout_type FOREIGN KEY (workout_type_id) REFERENCES workout_types (id),
    CONSTRAINT ck_training_sessions_capacity CHECK (capacity > 0),
    CONSTRAINT ck_training_sessions_available_spots CHECK (available_spots BETWEEN 0 AND capacity),
    CONSTRAINT ck_training_sessions_time CHECK (ends_at > starts_at),
    CONSTRAINT ck_training_sessions_status CHECK (status IN ('SCHEDULED', 'CANCELLED', 'COMPLETED'))
);

CREATE INDEX ix_training_sessions_starts_at ON training_sessions (starts_at);
CREATE INDEX ix_training_sessions_trainer_id ON training_sessions (trainer_id);
CREATE INDEX ix_training_sessions_gym_id ON training_sessions (gym_id);
