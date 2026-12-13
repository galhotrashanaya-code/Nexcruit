package notifications;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedList;

/**
 * Thread-safe manager for user notifications and interview reminders.
 * Uses synchronized blocks so background threads and the main menu can access notifications safely.
 */
public class NotificationManager implements Serializable {
    private static final long serialVersionUID = 1L;

    private final LinkedList<Notification> notifications;
    private int counter;

    public NotificationManager() {
        this.notifications = new LinkedList<Notification>();
        this.counter = 101;
    }

    public synchronized Notification addNotification(String userId, String title, String message) {
        if (userId == null || userId.trim().isEmpty()) {
            return null;
        }
        String id = "NTF-" + counter++;
        Notification ntf = new Notification(id, userId.trim().toUpperCase(), title, message);
        notifications.addFirst(ntf);
        return ntf;
    }

    public synchronized boolean hasNotificationWithTitleAndMessage(String userId, String title, String message) {
        for (Notification n : notifications) {
            if (n.getUserId().equalsIgnoreCase(userId)
                    && n.getTitle().equalsIgnoreCase(title)
                    && n.getMessage().equalsIgnoreCase(message)) {
                return true;
            }
        }
        return false;
    }

    public synchronized ArrayList<Notification> getNotificationsForUser(String userId) {
        ArrayList<Notification> result = new ArrayList<Notification>();
        if (userId == null) {
            return result;
        }
        for (Notification n : notifications) {
            if (n.getUserId().equalsIgnoreCase(userId.trim()) || "ALL".equalsIgnoreCase(n.getUserId())) {
                result.add(n);
            }
        }
        return result;
    }

    public synchronized int getUnreadCount(String userId) {
        int count = 0;
        for (Notification n : getNotificationsForUser(userId)) {
            if (!n.isRead()) {
                count++;
            }
        }
        return count;
    }

    public synchronized void markAllAsRead(String userId) {
        if (userId == null) {
            return;
        }
        for (Notification n : notifications) {
            if (n.getUserId().equalsIgnoreCase(userId.trim())) {
                n.setRead(true);
            }
        }
    }

    public synchronized ArrayList<Notification> getAllNotifications() {
        return new ArrayList<Notification>(notifications);
    }

    public synchronized void restoreNotifications(Collection<Notification> loaded) {
        notifications.clear();
        if (loaded == null) {
            return;
        }
        for (Notification n : loaded) {
            notifications.add(n);
            try {
                String[] parts = n.getNotificationId().split("-");
                if (parts.length == 2) {
                    int num = Integer.parseInt(parts[1]);
                    if (num >= counter) {
                        counter = num + 1;
                    }
                }
            } catch (NumberFormatException ignored) {
            }
        }
    }
}
