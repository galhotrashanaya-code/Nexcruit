package threads;

import interviews.Interview;
import interviews.InterviewManager;
import notifications.NotificationManager;

import java.util.ArrayList;

/**
 * Background Thread implementing Runnable to check scheduled interviews
 * and generate terminal reminders for candidates.
 * Module 3 Owner: Shanaya
 */
public class InterviewReminderThread implements Runnable {

    private final InterviewManager interviewManager;
    private final NotificationManager notificationManager;
    private volatile int remindersGenerated = 0;

    public InterviewReminderThread(InterviewManager interviewManager, NotificationManager notificationManager) {
        this.interviewManager = interviewManager;
        this.notificationManager = notificationManager;
    }

    @Override
    public void run() {
        try {
            ArrayList<Interview> scheduled = interviewManager.getScheduledReminders(null);
            for (Interview i : scheduled) {
                if (Thread.currentThread().isInterrupted()) {
                    return;
                }
                String title = "Interview Reminder (" + i.getInterviewId() + ")";
                String message = "Upcoming " + i.getRound().name() + " for Job " + i.getJobId()
                        + " on " + i.getScheduledDateTime() + " via " + i.getMode();

                if (notificationManager != null
                        && !notificationManager.hasNotificationWithTitleAndMessage(i.getCandidateId(), title, message)) {
                    notificationManager.addNotification(i.getCandidateId(), title, message);
                    remindersGenerated++;
                }
                Thread.sleep(15);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public int getRemindersGenerated() {
        return remindersGenerated;
    }
}
