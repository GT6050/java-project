CREATE TABLE membership_cards (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id BIGINT NOT NULL,
    card_plan_id BIGINT NOT NULL,
    remaining_visits INTEGER NOT NULL,
    valid_from DATE NOT NULL,
    valid_until DATE NOT NULL,
    price_paid NUMERIC(10, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    version BIGINT DEFAULT 0 NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_membership_cards_member FOREIGN KEY (member_id) REFERENCES members (id),
    CONSTRAINT fk_membership_cards_card_plan FOREIGN KEY (card_plan_id) REFERENCES card_plans (id),
    CONSTRAINT ck_membership_cards_remaining_visits CHECK (remaining_visits >= 0),
    CONSTRAINT ck_membership_cards_validity CHECK (valid_until >= valid_from),
    CONSTRAINT ck_membership_cards_price_paid CHECK (price_paid >= 0),
    CONSTRAINT ck_membership_cards_status CHECK (status IN ('ACTIVE', 'USED_UP', 'EXPIRED'))
);

CREATE INDEX ix_membership_cards_member_id ON membership_cards (member_id);
CREATE INDEX ix_membership_cards_valid_until ON membership_cards (valid_until);

CREATE TABLE enrollments (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id BIGINT NOT NULL,
    training_session_id BIGINT NOT NULL,
    membership_card_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    cancelled_at TIMESTAMP,
    checked_in_at TIMESTAMP,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_enrollments_member FOREIGN KEY (member_id) REFERENCES members (id),
    CONSTRAINT fk_enrollments_training_session FOREIGN KEY (training_session_id) REFERENCES training_sessions (id),
    CONSTRAINT fk_enrollments_membership_card FOREIGN KEY (membership_card_id) REFERENCES membership_cards (id),
    CONSTRAINT uk_enrollments_member_session UNIQUE (member_id, training_session_id),
    CONSTRAINT ck_enrollments_status
        CHECK (status IN ('ENROLLED', 'CANCELLED', 'LATE_CANCELLED', 'ATTENDED', 'NO_SHOW'))
);

CREATE INDEX ix_enrollments_status ON enrollments (status);
CREATE INDEX ix_enrollments_training_session_id ON enrollments (training_session_id);
CREATE INDEX ix_enrollments_membership_card_id ON enrollments (membership_card_id);
