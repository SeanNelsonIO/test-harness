CREATE TABLE IF NOT EXISTS claims (
    id          VARCHAR(36)  PRIMARY KEY,
    claimant_id VARCHAR(100) NOT NULL,
    status      VARCHAR(50)  NOT NULL,
    submitted_at VARCHAR(50) NOT NULL,
    test_id     VARCHAR(36)
);
