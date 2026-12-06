CREATE TABLE IF NOT EXISTS aics_inquiries (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    content VARCHAR(500) NOT NULL,
    answer TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS aics_inquiry_sources (
    inquiry_id BIGINT NOT NULL,
    source_order INT NOT NULL,
    title TEXT NOT NULL,
    chunk_id VARCHAR(100) NOT NULL,
    source_text TEXT NOT NULL,
    score DOUBLE NOT NULL,
    PRIMARY KEY (inquiry_id, source_order),
    CONSTRAINT fk_aics_sources_inquiry FOREIGN KEY (inquiry_id)
        REFERENCES aics_inquiries(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS aics_room_applications (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    applicant_name VARCHAR(50) NOT NULL,
    visit_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    purpose VARCHAR(500) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_aics_application_time CHECK (end_time > start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS aics_application_checkout (
    application_id BIGINT PRIMARY KEY,
    student_number CHAR(5) NOT NULL,
    checkout_code_hash CHAR(64) NOT NULL,
    checkout_photo MEDIUMBLOB,
    photo_type VARCHAR(10),
    checked_out_at TIMESTAMP NULL,
    CONSTRAINT fk_aics_checkout_application FOREIGN KEY (application_id)
        REFERENCES aics_room_applications(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;