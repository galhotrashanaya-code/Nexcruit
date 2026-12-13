-- ============================================================================
-- NEXCRUIT - SMART RECRUITMENT & APPLICANT TRACKING SYSTEM
-- Shared MySQL Database Schema (Module 4 - Sanchi)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS nexcruit_db;
USE nexcruit_db;

-- 1. Users table (Base authentication records for Candidates, Recruiters, Admins)
CREATE TABLE IF NOT EXISTS users (
    user_id VARCHAR(30) PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(128) NOT NULL,
    role VARCHAR(20) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Candidates profile table
CREATE TABLE IF NOT EXISTS candidates (
    candidate_id VARCHAR(30) PRIMARY KEY,
    phone VARCHAR(30),
    education VARCHAR(150),
    cgpa DOUBLE NOT NULL DEFAULT 0.0,
    experience_years INT NOT NULL DEFAULT 0,
    skills_csv TEXT,
    FOREIGN KEY (candidate_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 3. Recruiters profile table
CREATE TABLE IF NOT EXISTS recruiters (
    recruiter_id VARCHAR(30) PRIMARY KEY,
    company_name VARCHAR(150) NOT NULL,
    department VARCHAR(120),
    contact_number VARCHAR(30),
    FOREIGN KEY (recruiter_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 4. Jobs table
CREATE TABLE IF NOT EXISTS jobs (
    job_id VARCHAR(30) PRIMARY KEY,
    recruiter_id VARCHAR(30) NOT NULL,
    title VARCHAR(150) NOT NULL,
    company VARCHAR(150) NOT NULL,
    description TEXT,
    required_skills_csv TEXT,
    min_cgpa DOUBLE NOT NULL DEFAULT 0.0,
    min_experience INT NOT NULL DEFAULT 0,
    location VARCHAR(120),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    posted_date VARCHAR(25)
);

-- 5. Skills catalog table (Tracks demanded skills and normalized mappings)
CREATE TABLE IF NOT EXISTS skills (
    skill_id INT AUTO_INCREMENT PRIMARY KEY,
    skill_name VARCHAR(80) NOT NULL,
    entity_type VARCHAR(20) NOT NULL, -- 'JOB' or 'CANDIDATE'
    entity_id VARCHAR(30) NOT NULL,
    UNIQUE KEY uq_skill_entity (skill_name, entity_type, entity_id)
);

-- 6. Applications table
CREATE TABLE IF NOT EXISTS applications (
    application_id VARCHAR(30) PRIMARY KEY,
    job_id VARCHAR(30) NOT NULL,
    candidate_id VARCHAR(30) NOT NULL,
    application_date VARCHAR(25),
    status VARCHAR(30) NOT NULL,
    match_score DOUBLE NOT NULL DEFAULT 0.0,
    cgpa_eligible BOOLEAN NOT NULL DEFAULT TRUE,
    remarks TEXT,
    status_history TEXT,
    UNIQUE KEY uq_cand_job (candidate_id, job_id)
);

-- 7. Interviews table
CREATE TABLE IF NOT EXISTS interviews (
    interview_id VARCHAR(30) PRIMARY KEY,
    application_id VARCHAR(30) NOT NULL,
    candidate_id VARCHAR(30) NOT NULL,
    job_id VARCHAR(30) NOT NULL,
    recruiter_id VARCHAR(30) NOT NULL,
    round VARCHAR(40) NOT NULL,
    scheduled_datetime VARCHAR(50) NOT NULL,
    mode VARCHAR(120),
    status VARCHAR(30) NOT NULL,
    performance_rating INT DEFAULT 0,
    feedback TEXT,
    interview_history TEXT
);

-- 8. MatchResults table
CREATE TABLE IF NOT EXISTS match_results (
    application_id VARCHAR(30) PRIMARY KEY,
    candidate_id VARCHAR(30) NOT NULL,
    job_id VARCHAR(30) NOT NULL,
    match_percentage DOUBLE NOT NULL,
    weighted_score DOUBLE NOT NULL,
    cgpa_eligible BOOLEAN NOT NULL,
    matched_skills TEXT,
    missing_skills TEXT,
    evaluated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 9. PreparationResults table (Smart Interview Preparation Quiz History)
CREATE TABLE IF NOT EXISTS preparation_results (
    result_id VARCHAR(30) PRIMARY KEY,
    candidate_id VARCHAR(30) NOT NULL,
    job_id VARCHAR(30) NOT NULL,
    job_title VARCHAR(150),
    round VARCHAR(40) NOT NULL,
    total_questions INT NOT NULL,
    correct_answers INT NOT NULL,
    marks_obtained INT NOT NULL,
    max_marks INT NOT NULL,
    percentage DOUBLE NOT NULL,
    performance_level VARCHAR(100),
    weak_skills TEXT,
    attempt_datetime VARCHAR(40)
);

-- 10. LoginHistory table (Security Audit Trail)
CREATE TABLE IF NOT EXISTS login_history (
    log_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id VARCHAR(30),
    user_name VARCHAR(120),
    email VARCHAR(150) NOT NULL,
    role VARCHAR(20),
    login_datetime VARCHAR(40) NOT NULL,
    success BOOLEAN NOT NULL,
    status_note VARCHAR(255)
);

-- 11. Notifications table
CREATE TABLE IF NOT EXISTS notifications (
    notification_id VARCHAR(30) PRIMARY KEY,
    user_id VARCHAR(30) NOT NULL,
    title VARCHAR(150) NOT NULL,
    message TEXT NOT NULL,
    created_at VARCHAR(40),
    is_read BOOLEAN NOT NULL DEFAULT FALSE
);

-- 12. Favourite Jobs table
CREATE TABLE IF NOT EXISTS favourite_jobs (
    candidate_id VARCHAR(30) NOT NULL,
    job_id VARCHAR(30) NOT NULL,
    PRIMARY KEY (candidate_id, job_id)
);
