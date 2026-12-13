package threads;

import matching.CandidateMatchResult;
import matching.MatchEngine;
import notifications.NotificationManager;

import java.util.ArrayList;

/**
 * Background Consumer worker implementing Runnable to process candidate matching tasks asynchronously.
 * Demonstrates Thread lifecycle, synchronization, and wait/notifyAll coordination.
 * Module 3 Owner: Shanaya
 */
public class MatchingWorkerThread implements Runnable {

    private final EvaluationTaskQueue taskQueue;
    private final MatchEngine matchEngine;
    private final NotificationManager notificationManager;
    private final ArrayList<CandidateMatchResult> completedResults;
    private volatile int processedCount = 0;

    public MatchingWorkerThread(EvaluationTaskQueue taskQueue, MatchEngine matchEngine,
                                NotificationManager notificationManager) {
        this.taskQueue = taskQueue;
        this.matchEngine = matchEngine;
        this.notificationManager = notificationManager;
        this.completedResults = new ArrayList<CandidateMatchResult>();
    }

    @Override
    public void run() {
        try {
            while (true) {
                EvaluationTaskQueue.EvaluationTask task = taskQueue.consume();
                if (task == null) {
                    break; // Queue closed and drained
                }

                CandidateMatchResult result = matchEngine.evaluateCandidate(
                        task.getCandidate(), task.getJob(), task.getApplication());

                synchronized (completedResults) {
                    completedResults.add(result);
                    processedCount++;
                }

                if (notificationManager != null) {
                    String statusMsg = result.isCgpaEligible()
                            ? String.format("Background screening complete: %.1f%% match (CGPA Eligible).", result.getMatchPercentage())
                            : String.format("Background screening complete: CGPA %.2f below cutoff %.2f.",
                            result.getCandidate().getCgpa(), result.getJob().getMinCgpa());
                    notificationManager.addNotification(task.getCandidate().getUserId(),
                            "Application Evaluated (" + task.getJob().getJobId() + ")",
                            statusMsg);
                }

                // Yield briefly to simulate realistic async batch processing
                Thread.sleep(20);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public int getProcessedCount() {
        return processedCount;
    }

    public ArrayList<CandidateMatchResult> getCompletedResults() {
        synchronized (completedResults) {
            return new ArrayList<CandidateMatchResult>(completedResults);
        }
    }
}
