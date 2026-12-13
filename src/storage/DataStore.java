package storage;

import applications.Application;
import auth.LoginRecord;
import auth.User;
import interviews.Interview;
import jobs.Job;
import notifications.Notification;
import prep.PreparationResult;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;

/**
 * Composite container object holding all persistent Nexcruit system collections.
 * Preserves backward compatibility with Evaluation 1 binary files while adding
 * upgraded collections (loginHistory, favouriteJobs, preparationResults, notifications).
 */
public class DataStore implements Serializable {
    private static final long serialVersionUID = 1L;

    private ArrayList<User> users;
    private ArrayList<Job> jobs;
    private ArrayList<Application> applications;
    private ArrayList<Interview> interviews;

    // Upgraded state collections (null-guarded in getters for legacy file compatibility)
    private ArrayList<LoginRecord> loginHistory;
    private HashMap<String, LinkedHashSet<String>> favouriteJobs;
    private ArrayList<PreparationResult> preparationResults;
    private ArrayList<Notification> notifications;

    public DataStore() {
        this.users = new ArrayList<User>();
        this.jobs = new ArrayList<Job>();
        this.applications = new ArrayList<Application>();
        this.interviews = new ArrayList<Interview>();
        this.loginHistory = new ArrayList<LoginRecord>();
        this.favouriteJobs = new HashMap<String, LinkedHashSet<String>>();
        this.preparationResults = new ArrayList<PreparationResult>();
        this.notifications = new ArrayList<Notification>();
    }

    public DataStore(ArrayList<User> users, ArrayList<Job> jobs,
                     ArrayList<Application> applications, ArrayList<Interview> interviews) {
        this(users, jobs, applications, interviews, null, null, null, null);
    }

    public DataStore(ArrayList<User> users, ArrayList<Job> jobs,
                     ArrayList<Application> applications, ArrayList<Interview> interviews,
                     ArrayList<LoginRecord> loginHistory,
                     HashMap<String, LinkedHashSet<String>> favouriteJobs,
                     ArrayList<PreparationResult> preparationResults,
                     ArrayList<Notification> notifications) {
        this.users = (users != null) ? users : new ArrayList<User>();
        this.jobs = (jobs != null) ? jobs : new ArrayList<Job>();
        this.applications = (applications != null) ? applications : new ArrayList<Application>();
        this.interviews = (interviews != null) ? interviews : new ArrayList<Interview>();
        this.loginHistory = (loginHistory != null) ? loginHistory : new ArrayList<LoginRecord>();
        this.favouriteJobs = (favouriteJobs != null) ? favouriteJobs : new HashMap<String, LinkedHashSet<String>>();
        this.preparationResults = (preparationResults != null) ? preparationResults : new ArrayList<PreparationResult>();
        this.notifications = (notifications != null) ? notifications : new ArrayList<Notification>();
    }

    public ArrayList<User> getUsers() {
        if (users == null) users = new ArrayList<User>();
        return users;
    }

    public void setUsers(ArrayList<User> users) {
        this.users = users;
    }

    public ArrayList<Job> getJobs() {
        if (jobs == null) jobs = new ArrayList<Job>();
        return jobs;
    }

    public void setJobs(ArrayList<Job> jobs) {
        this.jobs = jobs;
    }

    public ArrayList<Application> getApplications() {
        if (applications == null) applications = new ArrayList<Application>();
        return applications;
    }

    public void setApplications(ArrayList<Application> applications) {
        this.applications = applications;
    }

    public ArrayList<Interview> getInterviews() {
        if (interviews == null) interviews = new ArrayList<Interview>();
        return interviews;
    }

    public void setInterviews(ArrayList<Interview> interviews) {
        this.interviews = interviews;
    }

    public ArrayList<LoginRecord> getLoginHistory() {
        if (loginHistory == null) loginHistory = new ArrayList<LoginRecord>();
        return loginHistory;
    }

    public void setLoginHistory(ArrayList<LoginRecord> loginHistory) {
        this.loginHistory = loginHistory;
    }

    public HashMap<String, LinkedHashSet<String>> getFavouriteJobs() {
        if (favouriteJobs == null) favouriteJobs = new HashMap<String, LinkedHashSet<String>>();
        return favouriteJobs;
    }

    public void setFavouriteJobs(HashMap<String, LinkedHashSet<String>> favouriteJobs) {
        this.favouriteJobs = favouriteJobs;
    }

    public ArrayList<PreparationResult> getPreparationResults() {
        if (preparationResults == null) preparationResults = new ArrayList<PreparationResult>();
        return preparationResults;
    }

    public void setPreparationResults(ArrayList<PreparationResult> preparationResults) {
        this.preparationResults = preparationResults;
    }

    public ArrayList<Notification> getNotifications() {
        if (notifications == null) notifications = new ArrayList<Notification>();
        return notifications;
    }

    public void setNotifications(ArrayList<Notification> notifications) {
        this.notifications = notifications;
    }
}
