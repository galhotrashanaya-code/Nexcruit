package prep;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Stores the evaluated quiz attempt results, marks, skill-wise performance, and weak-skill advice.
 * Module 3 Owner: Shanaya
 */
public class PreparationResult implements Serializable {
    private static final long serialVersionUID = 1L;

    private String resultId;
    private String candidateId;
    private String jobId;
    private String jobTitle;
    private PrepRound round;
    private int totalQuestions;
    private int correctAnswers;
    private int incorrectAnswers;
    private int marksObtained;
    private int maxMarks;
    private double percentage;
    private String performanceLevel;
    private String attemptDateTime;
    private HashMap<String, int[]> skillPerformance; // key: skillTag, value: [correct, total]
    private ArrayList<String> weakSkills;
    private ArrayList<String> suggestedTopics;

    public PreparationResult(String resultId, String candidateId, String jobId, String jobTitle,
                             PrepRound round, int totalQuestions, int correctAnswers, int marksObtained,
                             int maxMarks, HashMap<String, int[]> skillPerformance) {
        this.resultId = resultId;
        this.candidateId = candidateId;
        this.jobId = jobId;
        this.jobTitle = jobTitle;
        this.round = round;
        this.totalQuestions = totalQuestions;
        this.correctAnswers = correctAnswers;
        this.incorrectAnswers = Math.max(0, totalQuestions - correctAnswers);
        this.marksObtained = marksObtained;
        this.maxMarks = maxMarks;
        this.percentage = (maxMarks > 0) ? Math.round((((double) marksObtained / maxMarks) * 100.0) * 10.0) / 10.0 : 0.0;
        this.performanceLevel = computePerformanceLevel(this.percentage);
        this.attemptDateTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        this.skillPerformance = (skillPerformance != null) ? skillPerformance : new HashMap<String, int[]>();
        this.weakSkills = new ArrayList<String>();
        this.suggestedTopics = new ArrayList<String>();
        analyzeWeakSkills();
    }

    public PreparationResult(String resultId, String candidateId, String jobId, String jobTitle,
                             PrepRound round, int totalQuestions, int correctAnswers, int marksObtained,
                             int maxMarks, double percentage, String performanceLevel, String attemptDateTime,
                             String weakSkillsSummary) {
        this.resultId = resultId;
        this.candidateId = candidateId;
        this.jobId = jobId;
        this.jobTitle = jobTitle;
        this.round = round;
        this.totalQuestions = totalQuestions;
        this.correctAnswers = correctAnswers;
        this.incorrectAnswers = Math.max(0, totalQuestions - correctAnswers);
        this.marksObtained = marksObtained;
        this.maxMarks = maxMarks;
        this.percentage = percentage;
        this.performanceLevel = performanceLevel;
        this.attemptDateTime = attemptDateTime;
        this.skillPerformance = new HashMap<String, int[]>();
        this.weakSkills = new ArrayList<String>();
        this.suggestedTopics = new ArrayList<String>();
        if (weakSkillsSummary != null && !weakSkillsSummary.trim().isEmpty() && !"None".equalsIgnoreCase(weakSkillsSummary.trim())) {
            for (String w : weakSkillsSummary.split(",")) {
                if (!w.trim().isEmpty()) {
                    this.weakSkills.add(w.trim());
                }
            }
        }
    }

    private String computePerformanceLevel(double pct) {
        if (pct >= 85.0) return "EXCELLENT (Interview Ready)";
        if (pct >= 65.0) return "GOOD (Minor Revision Needed)";
        if (pct >= 45.0) return "AVERAGE (Practice Weak Areas)";
        return "NEEDS IMPROVEMENT (Focus on Fundamentals)";
    }

    private void analyzeWeakSkills() {
        for (Map.Entry<String, int[]> entry : skillPerformance.entrySet()) {
            int correct = entry.getValue()[0];
            int total = entry.getValue()[1];
            double ratio = (total > 0) ? ((double) correct / total) : 1.0;
            if (ratio < 0.70) {
                String skill = entry.getKey();
                weakSkills.add(skill);
                suggestedTopics.add(getSuggestionForSkill(skill));
            }
        }
    }

    private String getSuggestionForSkill(String skill) {
        String s = skill.toLowerCase();
        if (s.contains("java") || s.contains("oop")) {
            return "Revise Java OOP pillars (Inheritance, Polymorphism), Collections (ArrayList/HashMap), and Exception Handling.";
        }
        if (s.contains("sql") || s.contains("jdbc")) {
            return "Practice Primary/Foreign keys, SQL Joins, GROUP BY/HAVING, and JDBC PreparedStatement.";
        }
        if (s.contains("hr")) {
            return "Prepare STAR-method answers for teamwork, conflict resolution, and deadlines.";
        }
        return "Review core fundamentals and hands-on interview exercises for " + skill + ".";
    }

    public void displayPerformanceReport() {
        System.out.println("================================================================================");
        System.out.println("             SMART INTERVIEW PREPARATION - PERFORMANCE REPORT                   ");
        System.out.println("================================================================================");
        System.out.println(" Attempt ID        : " + resultId + "  | Date: " + attemptDateTime);
        System.out.println(" Target Job        : " + jobTitle + " (" + jobId + ")");
        System.out.println(" Preparation Round : " + round.getDescription());
        System.out.println("--------------------------------------------------------------------------------");
        System.out.println(" Total Questions   : " + totalQuestions);
        System.out.println(" Correct Answers   : " + correctAnswers);
        System.out.println(" Incorrect Answers : " + incorrectAnswers);
        System.out.println(" Marks Obtained    : " + marksObtained + " / " + maxMarks);
        System.out.printf(" Overall Percentage: %.1f%%%n", percentage);
        System.out.println(" Performance Level : " + performanceLevel);

        if (!skillPerformance.isEmpty()) {
            System.out.println("--------------------------------------------------------------------------------");
            System.out.println(" SKILL-WISE BREAKDOWN:");
            for (Map.Entry<String, int[]> entry : skillPerformance.entrySet()) {
                int c = entry.getValue()[0];
                int t = entry.getValue()[1];
                double pct = (t > 0) ? ((double) c / t) * 100.0 : 0.0;
                System.out.printf("   - %-18s : %d / %d (%.1f%%)%n", entry.getKey(), c, t, pct);
            }
        }

        System.out.println("--------------------------------------------------------------------------------");
        if (weakSkills.isEmpty()) {
            System.out.println(" Weak Skills       : None detected! Great preparation across all tested topics.");
        } else {
            System.out.println(" Weak Skills       : " + String.join(", ", weakSkills));
            System.out.println(" Suggested Topics  :");
            for (String tip : suggestedTopics) {
                System.out.println("   * " + tip);
            }
        }
        System.out.println("================================================================================");
    }

    public String getResultId() { return resultId; }
    public String getCandidateId() { return candidateId; }
    public String getJobId() { return jobId; }
    public String getJobTitle() { return jobTitle; }
    public PrepRound getRound() { return round; }
    public int getTotalQuestions() { return totalQuestions; }
    public int getCorrectAnswers() { return correctAnswers; }
    public int getIncorrectAnswers() { return incorrectAnswers; }
    public int getMarksObtained() { return marksObtained; }
    public int getMaxMarks() { return maxMarks; }
    public double getPercentage() { return percentage; }
    public String getPerformanceLevel() { return performanceLevel; }
    public String getAttemptDateTime() { return attemptDateTime; }
    public ArrayList<String> getWeakSkills() { return new ArrayList<String>(weakSkills); }
    public ArrayList<String> getSuggestedTopics() { return new ArrayList<String>(suggestedTopics); }
}
