package threads;

import applications.Application;
import auth.Candidate;
import jobs.Job;

import java.util.LinkedList;

/**
 * Shared synchronized task buffer implementing the Producer-Consumer pattern
 * using synchronized methods, wait(), and notifyAll().
 * Module 3 Owner: Shanaya
 */
public class EvaluationTaskQueue {

    public static class EvaluationTask {
        private final Candidate candidate;
        private final Job job;
        private final Application application;

        public EvaluationTask(Candidate candidate, Job job, Application application) {
            this.candidate = candidate;
            this.job = job;
            this.application = application;
        }

        public Candidate getCandidate() { return candidate; }
        public Job getJob() { return job; }
        public Application getApplication() { return application; }
    }

    private final LinkedList<EvaluationTask> buffer;
    private final int capacity;
    private boolean closed = false;

    public EvaluationTaskQueue(int capacity) {
        this.buffer = new LinkedList<EvaluationTask>();
        this.capacity = Math.max(1, capacity);
    }

    public synchronized void produce(EvaluationTask task) throws InterruptedException {
        while (buffer.size() >= capacity && !closed) {
            wait();
        }
        if (!closed && task != null) {
            buffer.addLast(task);
            notifyAll();
        }
    }

    public synchronized EvaluationTask consume() throws InterruptedException {
        while (buffer.isEmpty() && !closed) {
            wait();
        }
        if (buffer.isEmpty() && closed) {
            return null;
        }
        EvaluationTask task = buffer.removeFirst();
        notifyAll();
        return task;
    }

    public synchronized void closeQueue() {
        this.closed = true;
        notifyAll();
    }

    public synchronized int size() {
        return buffer.size();
    }
}
