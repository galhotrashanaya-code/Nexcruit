package prep;

import java.io.Serializable;

/**
 * Interview Preparation Rounds supported in Smart Interview Preparation System.
 * Module 3 Owner: Shanaya
 */
public enum PrepRound implements Serializable {
    TECHNICAL_ROUND("Technical Round (Core Concepts & Problem Solving)"),
    HR_ROUND("HR Round (Behavioral, Communication & Culture Fit)"),
    SKILL_BASED_ROUND("Skill-Based Round (Job Required Technical Stack)"),
    DATABASE_SQL_ROUND("Database / SQL & JDBC Round");

    private final String description;

    PrepRound(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
