package interviews;

import applications.ApplicationManager;
import exceptions.DuplicateSlotException;
import exceptions.InvalidInputException;
import notifications.NotificationManager;
import utils.ApplicationStatus;
import utils.InputValidator;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;

/**
 * Manages scheduling, duplicate slot prevention, performance feedback, and application status sync.
 * Module 3 Owner: Shanaya
 */
public class InterviewManager implements Serializable {
    private static final long serialVersionUID = 1L;

    private LinkedHashMap<String, Interview> interviewsMap;
    private int interviewCounter;

    public InterviewManager() {
        this.interviewsMap = new LinkedHashMap<String, Interview>();
        this.interviewCounter = 101;
    }

    /**
     * Checks if a candidate already has an active scheduled interview at the given date & time.
     */
    public boolean hasDuplicateSlot(String candidateId, String scheduledDateTime) {
        if (candidateId == null || scheduledDateTime == null) {
            return false;
        }
        String cleanCand = candidateId.trim();
        String cleanTime = scheduledDateTime.trim();
        for (Interview i : interviewsMap.values()) {
            if (i.getCandidateId().equalsIgnoreCase(cleanCand)
                    && i.getScheduledDateTime().equalsIgnoreCase(cleanTime)
                    && i.getStatus() == InterviewStatus.SCHEDULED) {
                return true;
            }
        }
        return false;
    }

    /**
     * Schedules a new interview round while preventing duplicate slots for the same candidate.
     */
    public synchronized Interview scheduleInterview(String applicationId, String candidateId, String jobId,
                                                    String recruiterId, InterviewRound round,
                                                    String scheduledDateTime, String mode)
            throws InvalidInputException, DuplicateSlotException {

        if (!InputValidator.isNonEmpty(applicationId)) {
            throw new InvalidInputException("Application ID cannot be empty.");
        }
        if (!InputValidator.isNonEmpty(candidateId)) {
            throw new InvalidInputException("Candidate ID cannot be empty.");
        }
        if (!InputValidator.isNonEmpty(jobId)) {
            throw new InvalidInputException("Job ID cannot be empty.");
        }
        if (round == null) {
            throw new InvalidInputException("Interview round must be selected.");
        }
        if (!InputValidator.isNonEmpty(scheduledDateTime)) {
            throw new InvalidInputException("Scheduled date and time cannot be empty.");
        }

        if (hasDuplicateSlot(candidateId, scheduledDateTime)) {
            throw new DuplicateSlotException("Candidate " + candidateId.trim().toUpperCase()
                    + " already has an interview scheduled at " + scheduledDateTime.trim() + ".");
        }

        String interviewId = "INT-" + interviewCounter++;
        Interview interview = new Interview(interviewId, applicationId.trim().toUpperCase(),
                candidateId.trim().toUpperCase(), jobId.trim().toUpperCase(),
                recruiterId != null ? recruiterId.trim().toUpperCase() : "REC-UNKNOWN",
                round, scheduledDateTime.trim(), mode);

        interviewsMap.put(interviewId, interview);
        return interview;
    }

    public Interview getInterviewById(String interviewId) {
        if (interviewId == null) return null;
        return interviewsMap.get(interviewId.trim().toUpperCase());
    }

    public ArrayList<Interview> getInterviewsByCandidate(String candidateId) {
        ArrayList<Interview> list = new ArrayList<Interview>();
        if (candidateId == null) return list;

        for (Interview i : interviewsMap.values()) {
            if (candidateId.equalsIgnoreCase(i.getCandidateId())) {
                list.add(i);
            }
        }
        return list;
    }

    public ArrayList<Interview> getInterviewsByRecruiter(String recruiterId) {
        ArrayList<Interview> list = new ArrayList<Interview>();
        if (recruiterId == null) return list;

        for (Interview i : interviewsMap.values()) {
            if (recruiterId.equalsIgnoreCase(i.getRecruiterId())) {
                list.add(i);
            }
        }
        return list;
    }

    public ArrayList<Interview> getInterviewsByApplication(String applicationId) {
        ArrayList<Interview> list = new ArrayList<Interview>();
        if (applicationId == null) return list;
        for (Interview i : interviewsMap.values()) {
            if (applicationId.equalsIgnoreCase(i.getApplicationId())) {
                list.add(i);
            }
        }
        return list;
    }

    public synchronized ArrayList<Interview> getScheduledReminders(String candidateId) {
        ArrayList<Interview> list = new ArrayList<Interview>();
        for (Interview i : interviewsMap.values()) {
            boolean matchesCandidate = (candidateId == null || candidateId.equalsIgnoreCase(i.getCandidateId()));
            if (matchesCandidate && i.getStatus() == InterviewStatus.SCHEDULED) {
                list.add(i);
            }
        }
        return list;
    }

    public boolean updateInterviewStatus(String interviewId, InterviewStatus newStatus, String feedback) {
        return updateInterviewStatus(interviewId, newStatus, feedback, 0, null, null);
    }

    /**
     * Updates interview status, rating, feedback, and automatically synchronizes ApplicationStatus & Notifications.
     */
    public synchronized boolean updateInterviewStatus(String interviewId, InterviewStatus newStatus, String feedback,
                                                      int performanceRating, ApplicationManager applicationManager,
                                                      NotificationManager notificationManager) {
        Interview interview = getInterviewById(interviewId);
        if (interview == null || newStatus == null) {
            return false;
        }

        interview.setStatus(newStatus);
        if (feedback != null && !feedback.trim().isEmpty()) {
            interview.setFeedback(feedback.trim());
        }
        if (performanceRating > 0 && performanceRating <= 10) {
            interview.setPerformanceRating(performanceRating);
        }
        interview.addHistoryEntry("Status -> " + newStatus.name()
                + (performanceRating > 0 ? " | Rating: " + performanceRating + "/10" : "")
                + " | Notes: " + interview.getFeedback());

        // Maintain automatic consistency between Interview outcome and ApplicationStatus
        if (applicationManager != null) {
            if (newStatus == InterviewStatus.FAILED) {
                applicationManager.updateStatus(interview.getApplicationId(), ApplicationStatus.REJECTED,
                        "Rejected after " + interview.getRound().name() + ": " + interview.getFeedback());
            } else if (newStatus == InterviewStatus.PASSED && interview.getRound() == InterviewRound.FINAL_ROUND) {
                applicationManager.updateStatus(interview.getApplicationId(), ApplicationStatus.SELECTED,
                        "Selected after passing Final Round: " + interview.getFeedback());
            } else if (newStatus == InterviewStatus.PASSED) {
                applicationManager.updateStatus(interview.getApplicationId(), ApplicationStatus.SHORTLISTED,
                        "Passed " + interview.getRound().name() + " (" + interview.getPerformanceRating() + "/10) - Eligible for next round");
            }
        }

        if (notificationManager != null) {
            notificationManager.addNotification(interview.getCandidateId(),
                    "Interview Result Update (" + interview.getInterviewId() + ")",
                    "Your " + interview.getRound().name() + " for Job " + interview.getJobId()
                            + " is now marked: " + newStatus.name());
        }

        return true;
    }

    public synchronized ArrayList<Interview> getAllInterviews() {
        return new ArrayList<Interview>(interviewsMap.values());
    }

    public synchronized void restoreInterviews(Collection<Interview> loadedInterviews) {
        interviewsMap.clear();
        if (loadedInterviews == null) return;

        for (Interview i : loadedInterviews) {
            interviewsMap.put(i.getInterviewId(), i);
            try {
                String[] parts = i.getInterviewId().split("-");
                if (parts.length == 2) {
                    int num = Integer.parseInt(parts[1]);
                    if (num >= interviewCounter) {
                        interviewCounter = num + 1;
                    }
                }
            } catch (NumberFormatException ignored) {
            }
        }
    }
}
