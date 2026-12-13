package applications;

import exceptions.DuplicateApplicationException;
import exceptions.InvalidInputException;
import utils.ApplicationStatus;

import java.io.Serializable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.stream.Collectors;

/**
 * Manages application submission, duplicate prevention, status lifecycle timeline,
 * and FIFO Queue-based application processing.
 * Module 2 Owner: Himani
 *
 * Concepts used:
 * - LinkedHashMap, LinkedList (Queue), ArrayDeque (Deque), ArrayList
 * - Iterator for safe collection traversal
 * - Stream API filter()
 * - Custom Exceptions (DuplicateApplicationException, InvalidInputException)
 */
public class ApplicationManager implements Serializable {
    private static final long serialVersionUID = 1L;

    private LinkedHashMap<String, Application> applicationsMap;
    private Queue<Application> processingQueue;
    private Deque<String> recentProcessingLog;
    private int applicationCounter;

    public ApplicationManager() {
        this.applicationsMap = new LinkedHashMap<String, Application>();
        this.processingQueue = new LinkedList<Application>();
        this.recentProcessingLog = new ArrayDeque<String>();
        this.applicationCounter = 101;
    }

    private void ensureQueueInitialized() {
        if (processingQueue == null) {
            processingQueue = new LinkedList<Application>();
            rebuildQueueFromPending();
        }
        if (recentProcessingLog == null) {
            recentProcessingLog = new ArrayDeque<String>();
        }
    }

    private void rebuildQueueFromPending() {
        processingQueue.clear();
        for (Application app : applicationsMap.values()) {
            if (app.getStatus() == ApplicationStatus.APPLIED) {
                processingQueue.offer(app);
            }
        }
    }

    public boolean hasCandidateApplied(String candidateId, String jobId) {
        if (candidateId == null || jobId == null) {
            return false;
        }
        for (Application app : applicationsMap.values()) {
            if (app.getCandidateId().equalsIgnoreCase(candidateId.trim()) &&
                app.getJobId().equalsIgnoreCase(jobId.trim())) {
                return true;
            }
        }
        return false;
    }

    public Application applyForJob(String candidateId, String jobId)
            throws DuplicateApplicationException, InvalidInputException {
        ensureQueueInitialized();

        if (candidateId == null || candidateId.trim().isEmpty()) {
            throw new InvalidInputException("Candidate ID is required.");
        }
        if (jobId == null || jobId.trim().isEmpty()) {
            throw new InvalidInputException("Job ID is required.");
        }

        String cleanCandidateId = candidateId.trim().toUpperCase();
        String cleanJobId = jobId.trim().toUpperCase();

        if (hasCandidateApplied(cleanCandidateId, cleanJobId)) {
            throw new DuplicateApplicationException("Candidate " + cleanCandidateId +
                    " has already applied for Job " + cleanJobId + ".");
        }

        String appId = "APP-" + applicationCounter++;
        Application application = new Application(appId, cleanJobId, cleanCandidateId);
        applicationsMap.put(appId, application);

        // Add newly submitted application into FIFO processing queue
        processingQueue.offer(application);
        recentProcessingLog.addFirst("QUEUED: " + appId + " (Cand: " + cleanCandidateId + ", Job: " + cleanJobId + ")");
        if (recentProcessingLog.size() > 25) {
            recentProcessingLog.removeLast();
        }
        return application;
    }

    public Application getApplicationById(String applicationId) {
        if (applicationId == null) return null;
        return applicationsMap.get(applicationId.trim().toUpperCase());
    }

    public ArrayList<Application> getApplicationsByCandidate(String candidateId) {
        if (candidateId == null) return new ArrayList<Application>();
        List<Application> result = applicationsMap.values().stream()
                .filter(app -> app.getCandidateId().equalsIgnoreCase(candidateId.trim()))
                .collect(Collectors.toList());
        return new ArrayList<Application>(result);
    }

    public ArrayList<Application> getApplicationsByJob(String jobId) {
        if (jobId == null) return new ArrayList<Application>();
        List<Application> result = applicationsMap.values().stream()
                .filter(app -> app.getJobId().equalsIgnoreCase(jobId.trim()))
                .collect(Collectors.toList());
        return new ArrayList<Application>(result);
    }

    public ArrayList<Application> getPendingApplications() {
        List<Application> pending = applicationsMap.values().stream()
                .filter(app -> app.getStatus() == ApplicationStatus.APPLIED
                        || app.getStatus() == ApplicationStatus.UNDER_REVIEW)
                .collect(Collectors.toList());
        return new ArrayList<Application>(pending);
    }

    public ArrayList<Application> getPendingApplicationsForRecruiter(ArrayList<String> recruiterJobIds) {
        ArrayList<Application> result = new ArrayList<Application>();
        if (recruiterJobIds == null) return result;
        for (Application app : getPendingApplications()) {
            for (String jId : recruiterJobIds) {
                if (app.getJobId().equalsIgnoreCase(jId)) {
                    result.add(app);
                    break;
                }
            }
        }
        return result;
    }

    /**
     * Checks if candidate has been shortlisted (or progressed beyond shortlisting) for a specific job.
     * Used by Module 3 Smart Interview Preparation access control.
     */
    public boolean isCandidateShortlistedForJob(String candidateId, String jobId) {
        if (candidateId == null || jobId == null) return false;
        for (Application app : applicationsMap.values()) {
            if (app.getCandidateId().equalsIgnoreCase(candidateId.trim())
                    && app.getJobId().equalsIgnoreCase(jobId.trim())) {
                ApplicationStatus st = app.getStatus();
                return st == ApplicationStatus.SHORTLISTED
                        || st == ApplicationStatus.INTERVIEW_SCHEDULED
                        || st == ApplicationStatus.SELECTED;
            }
        }
        return false;
    }

    public ArrayList<Application> getShortlistedApplicationsForCandidate(String candidateId) {
        ArrayList<Application> list = new ArrayList<Application>();
        for (Application app : getApplicationsByCandidate(candidateId)) {
            ApplicationStatus st = app.getStatus();
            if (st == ApplicationStatus.SHORTLISTED
                    || st == ApplicationStatus.INTERVIEW_SCHEDULED
                    || st == ApplicationStatus.SELECTED) {
                list.add(app);
            }
        }
        return list;
    }

    public boolean updateStatus(String applicationId, ApplicationStatus newStatus, String remarks) {
        Application app = getApplicationById(applicationId);
        if (app != null && newStatus != null) {
            app.updateStatusWithHistory(newStatus, remarks);
            ensureQueueInitialized();
            recentProcessingLog.addFirst("UPDATED: " + applicationId + " -> " + newStatus.name());
            return true;
        }
        return false;
    }

    // =========================================================================
    // NEW FEATURE E: QUEUE-BASED APPLICATION PROCESSING
    // =========================================================================

    public boolean enqueueApplication(String applicationId) throws InvalidInputException {
        ensureQueueInitialized();
        Application app = getApplicationById(applicationId);
        if (app == null) {
            throw new InvalidInputException("Application ID not found: " + applicationId);
        }
        // Prevent duplicate enqueue using Iterator
        Iterator<Application> it = processingQueue.iterator();
        while (it.hasNext()) {
            if (it.next().getApplicationId().equalsIgnoreCase(app.getApplicationId())) {
                return false;
            }
        }
        processingQueue.offer(app);
        return true;
    }

    public Application peekNextQueuedApplication() {
        ensureQueueInitialized();
        return processingQueue.peek();
    }

    /**
     * Processes the next application from the FIFO queue.
     * Moves status from APPLIED to targetStatus (typically UNDER_REVIEW, SHORTLISTED, or REJECTED).
     */
    public Application processNextQueuedApplication(ApplicationStatus targetStatus, String remarks)
            throws InvalidInputException {
        ensureQueueInitialized();
        if (processingQueue.isEmpty()) {
            throw new InvalidInputException("Application processing queue is empty. Nothing to process.");
        }
        if (targetStatus == null) {
            throw new InvalidInputException("Target application status cannot be null.");
        }

        Application next = processingQueue.poll();
        next.updateStatusWithHistory(targetStatus,
                (remarks != null && !remarks.trim().isEmpty())
                        ? remarks.trim()
                        : "Processed from screening queue to " + targetStatus.name());
        recentProcessingLog.addFirst("PROCESSED: " + next.getApplicationId() + " -> " + targetStatus.name());
        return next;
    }

    public ArrayList<Application> getQueuedApplications() {
        ensureQueueInitialized();
        return new ArrayList<Application>(processingQueue);
    }

    public int getQueueSize() {
        ensureQueueInitialized();
        return processingQueue.size();
    }

    public ArrayList<String> getRecentProcessingLog() {
        ensureQueueInitialized();
        return new ArrayList<String>(recentProcessingLog);
    }

    public ArrayList<Application> getAllApplications() {
        return new ArrayList<Application>(applicationsMap.values());
    }

    public void restoreApplications(Collection<Application> loadedApplications) {
        ensureQueueInitialized();
        applicationsMap.clear();
        processingQueue.clear();
        if (loadedApplications == null) return;

        for (Application app : loadedApplications) {
            applicationsMap.put(app.getApplicationId(), app);
            if (app.getStatus() == ApplicationStatus.APPLIED) {
                processingQueue.offer(app);
            }
            try {
                String[] parts = app.getApplicationId().split("-");
                if (parts.length == 2) {
                    int num = Integer.parseInt(parts[1]);
                    if (num >= applicationCounter) {
                        applicationCounter = num + 1;
                    }
                }
            } catch (NumberFormatException ignored) {
            }
        }
    }
}
