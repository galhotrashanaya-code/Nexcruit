package applications;

import utils.ApplicationStatus;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedList;
import java.util.ListIterator;

/**
 * Represents a candidate's job application along with full status history timeline.
 * Module 2 Owner: Himani
 *
 * Concepts used:
 * - LinkedList for application status timeline
 * - ListIterator for bidirectional timeline traversal
 * - ApplicationStatus enum
 * - Serializable
 */
public class Application implements Serializable {
    private static final long serialVersionUID = 1L;

    private String applicationId;
    private String jobId;
    private String candidateId;
    private String applicationDate;
    private ApplicationStatus status;
    private double matchScore;
    private boolean cgpaEligible;
    private String remarks;
    private LinkedList<String> statusHistory;

    public Application(String applicationId, String jobId, String candidateId) {
        this.applicationId = applicationId;
        this.jobId = jobId;
        this.candidateId = candidateId;
        this.applicationDate = LocalDate.now().toString();
        this.status = ApplicationStatus.APPLIED;
        this.matchScore = 0.0;
        this.cgpaEligible = true;
        this.remarks = "Application received and queued for screening.";
        this.statusHistory = new LinkedList<String>();
        recordHistoryEntry(ApplicationStatus.APPLIED, this.remarks);
    }

    private void ensureHistoryInitialized() {
        if (statusHistory == null) {
            statusHistory = new LinkedList<String>();
            statusHistory.add("[" + applicationDate + "] " + status.name() + " - " + remarks);
        }
    }

    public void recordHistoryEntry(ApplicationStatus statusStage, String note) {
        ensureHistoryInitialized();
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        String entry = "[" + ts + "] " + statusStage.name() + " -> " + (note != null ? note : "");
        statusHistory.add(entry);
    }

    public void updateStatusWithHistory(ApplicationStatus newStatus, String newRemarks) {
        this.status = newStatus;
        if (newRemarks != null && !newRemarks.trim().isEmpty()) {
            this.remarks = newRemarks.trim();
        }
        recordHistoryEntry(newStatus, this.remarks);
    }

    public LinkedList<String> getStatusHistory() {
        ensureHistoryInitialized();
        return new LinkedList<String>(statusHistory);
    }

    public void setStatusHistory(LinkedList<String> statusHistory) {
        if (statusHistory != null) {
            this.statusHistory = new LinkedList<String>(statusHistory);
        } else {
            this.statusHistory = new LinkedList<String>();
        }
    }

    /**
     * Displays application status timeline using ListIterator.
     */
    public void displayTimeline() {
        ensureHistoryInitialized();
        System.out.println("--------------------------------------------------------------------------------");
        System.out.println(" Application Timeline: " + applicationId + " | Job: " + jobId + " | Current: " + status.name());
        System.out.println("--------------------------------------------------------------------------------");
        int step = 1;
        ListIterator<String> iterator = statusHistory.listIterator();
        while (iterator.hasNext()) {
            System.out.println("  Step " + (step++) + ": " + iterator.next());
        }
        System.out.println("--------------------------------------------------------------------------------");
    }

    public void displaySummary() {
        System.out.printf("[%s] Job: %-8s | Candidate: %-8s | Match: %5.1f%% | CGPA OK: %-5s | Status: %s%n",
                applicationId, jobId, candidateId, matchScore, (cgpaEligible ? "YES" : "NO"), status.name());
    }

    public String getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(String applicationId) {
        this.applicationId = applicationId;
    }

    public String getJobId() {
        return jobId;
    }

    public void setJobId(String jobId) {
        this.jobId = jobId;
    }

    public String getCandidateId() {
        return candidateId;
    }

    public void setCandidateId(String candidateId) {
        this.candidateId = candidateId;
    }

    public String getApplicationDate() {
        return applicationDate;
    }

    public void setApplicationDate(String applicationDate) {
        this.applicationDate = applicationDate;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public void setStatus(ApplicationStatus status) {
        this.status = status;
    }

    public double getMatchScore() {
        return matchScore;
    }

    public void setMatchScore(double matchScore) {
        this.matchScore = matchScore;
    }

    public boolean isCgpaEligible() {
        return cgpaEligible;
    }

    public void setCgpaEligible(boolean cgpaEligible) {
        this.cgpaEligible = cgpaEligible;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    @Override
    public String toString() {
        return applicationId + " [Job: " + jobId + ", Candidate: " + candidateId + ", Status: " + status + ", Score: " + matchScore + "%]";
    }
}
