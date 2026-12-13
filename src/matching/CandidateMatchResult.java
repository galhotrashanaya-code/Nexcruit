package matching;

import applications.Application;
import auth.Candidate;
import jobs.Job;

import java.io.Serializable;
import java.util.ArrayList;

/**
 * Helper class storing full evaluation metrics and weighted score breakdown for a candidate.
 * Concept used: Encapsulation, StringBuilder, Serializable.
 */
public class CandidateMatchResult implements Serializable {
    private static final long serialVersionUID = 1L;

    private Candidate candidate;
    private Application application;
    private Job job;
    private double matchPercentage;
    private boolean cgpaEligible;
    private ArrayList<String> matchedSkills;
    private ArrayList<String> missingSkills;
    private double weightedScore;

    // Detailed weighted component breakdown
    private double skillsComponent;     // out of 50.0
    private double cgpaComponent;       // out of 25.0
    private double educationComponent;  // out of 15.0
    private double experienceComponent; // out of 10.0

    public CandidateMatchResult(Candidate candidate, Application application, Job job,
                                double matchPercentage, boolean cgpaEligible,
                                ArrayList<String> matchedSkills, ArrayList<String> missingSkills,
                                double weightedScore) {
        this(candidate, application, job, matchPercentage, cgpaEligible,
                matchedSkills, missingSkills, weightedScore,
                (matchPercentage / 100.0) * 50.0, 0.0, 0.0, 0.0);
    }

    public CandidateMatchResult(Candidate candidate, Application application, Job job,
                                double matchPercentage, boolean cgpaEligible,
                                ArrayList<String> matchedSkills, ArrayList<String> missingSkills,
                                double weightedScore, double skillsComponent,
                                double cgpaComponent, double educationComponent, double experienceComponent) {
        this.candidate = candidate;
        this.application = application;
        this.job = job;
        this.matchPercentage = matchPercentage;
        this.cgpaEligible = cgpaEligible;
        this.matchedSkills = (matchedSkills != null) ? matchedSkills : new ArrayList<String>();
        this.missingSkills = (missingSkills != null) ? missingSkills : new ArrayList<String>();
        this.weightedScore = weightedScore;
        this.skillsComponent = skillsComponent;
        this.cgpaComponent = cgpaComponent;
        this.educationComponent = educationComponent;
        this.experienceComponent = experienceComponent;
    }

    public Candidate getCandidate() {
        return candidate;
    }

    public Application getApplication() {
        return application;
    }

    public Job getJob() {
        return job;
    }

    public double getMatchPercentage() {
        return matchPercentage;
    }

    public boolean isCgpaEligible() {
        return cgpaEligible;
    }

    public ArrayList<String> getMatchedSkills() {
        return matchedSkills;
    }

    public ArrayList<String> getMissingSkills() {
        return missingSkills;
    }

    public double getWeightedScore() {
        return weightedScore;
    }

    public double getSkillsComponent() {
        return skillsComponent;
    }

    public double getCgpaComponent() {
        return cgpaComponent;
    }

    public double getEducationComponent() {
        return educationComponent;
    }

    public double getExperienceComponent() {
        return experienceComponent;
    }

    /**
     * Generates a human-readable explanation using StringBuilder.
     */
    public String buildExplanation() {
        StringBuilder sb = new StringBuilder();
        sb.append("Candidate: ").append(candidate.getName()).append(" (").append(candidate.getUserId()).append(")\n");
        sb.append("  Skill Match     : ").append(String.format("%.1f%%", matchPercentage))
          .append(" -> Matched: ").append(matchedSkills.isEmpty() ? "None" : String.join(", ", matchedSkills))
          .append(" | Missing: ").append(missingSkills.isEmpty() ? "None" : String.join(", ", missingSkills)).append("\n");
        sb.append("  CGPA Eligibility: ").append(cgpaEligible ? "ELIGIBLE" : "INELIGIBLE")
          .append(String.format(" (Candidate %.2f vs Min %.2f)", candidate.getCgpa(), job.getMinCgpa())).append("\n");
        sb.append(String.format("  Weighted Breakdown: Skills %.1f/50 + CGPA %.1f/25 + Edu %.1f/15 + Exp %.1f/10 = %.1f/100",
                skillsComponent, cgpaComponent, educationComponent, experienceComponent, weightedScore));
        return sb.toString();
    }

    @Override
    public String toString() {
        return "[" + candidate.getUserId() + "] " + candidate.getName() + " | Match: " +
                matchPercentage + "% | Weighted: " + weightedScore + " | Eligible: " + (cgpaEligible ? "YES" : "NO");
    }
}
