package reports;

import applications.Application;
import applications.ApplicationManager;
import auth.AuthManager;
import auth.Candidate;
import auth.Recruiter;
import auth.User;
import interviews.Interview;
import interviews.InterviewManager;
import interviews.InterviewStatus;
import jobs.Job;
import jobs.JobManager;
import prep.PreparationResult;
import prep.QuizManager;
import utils.ApplicationStatus;
import utils.ConsoleUI;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Generates recruitment reports, skill analytics, interview analytics,
 * candidate-wise reports, and executive summaries.
 * Module 4 Owner: Sanchi
 *
 * Concepts used:
 * - Collections (ArrayList, HashMap, TreeMap)
 * - Stream API & Lambda Expressions (filter, sorted, count)
 * - Clean dynamic computation from live managers
 */
public class ReportManager {

    private AuthManager authManager;
    private JobManager jobManager;
    private ApplicationManager applicationManager;
    private InterviewManager interviewManager;
    private QuizManager quizManager;

    public ReportManager(AuthManager authManager, JobManager jobManager,
                         ApplicationManager applicationManager, InterviewManager interviewManager) {
        this(authManager, jobManager, applicationManager, interviewManager, null);
    }

    public ReportManager(AuthManager authManager, JobManager jobManager,
                         ApplicationManager applicationManager, InterviewManager interviewManager,
                         QuizManager quizManager) {
        this.authManager = authManager;
        this.jobManager = jobManager;
        this.applicationManager = applicationManager;
        this.interviewManager = interviewManager;
        this.quizManager = quizManager;
    }

    public void setQuizManager(QuizManager quizManager) {
        this.quizManager = quizManager;
    }

    public double calculateSelectionRatio() {
        ArrayList<Application> allApps = applicationManager.getAllApplications();
        if (allApps.isEmpty()) return 0.0;
        long selected = allApps.stream()
                .filter(a -> a.getStatus() == ApplicationStatus.SELECTED)
                .count();
        return Math.round((((double) selected / allApps.size()) * 100.0) * 10.0) / 10.0;
    }

    public double calculateInterviewSuccessRatio() {
        ArrayList<Interview> all = interviewManager.getAllInterviews();
        long completedOrDecided = all.stream()
                .filter(i -> i.getStatus() == InterviewStatus.PASSED
                        || i.getStatus() == InterviewStatus.FAILED
                        || i.getStatus() == InterviewStatus.COMPLETED)
                .count();
        if (completedOrDecided == 0) return 0.0;
        long passed = all.stream()
                .filter(i -> i.getStatus() == InterviewStatus.PASSED)
                .count();
        return Math.round((((double) passed / completedOrDecided) * 100.0) * 10.0) / 10.0;
    }

    public ArrayList<String[]> buildSummaryRows() {
        ArrayList<User> allUsers = authManager.getAllUsers();
        ArrayList<Job> allJobs = jobManager.getAllJobs();
        ArrayList<Application> allApps = applicationManager.getAllApplications();
        ArrayList<Interview> allInterviews = interviewManager.getAllInterviews();

        long activeJobs = allJobs.stream().filter(Job::isActive).count();
        long shortlisted = allApps.stream().filter(a -> a.getStatus() == ApplicationStatus.SHORTLISTED).count();
        long selected = allApps.stream().filter(a -> a.getStatus() == ApplicationStatus.SELECTED).count();
        long rejected = allApps.stream().filter(a -> a.getStatus() == ApplicationStatus.REJECTED).count();

        ArrayList<String[]> rows = new ArrayList<String[]>();
        rows.add(new String[]{"Total Registered Users", String.valueOf(allUsers.size())});
        rows.add(new String[]{"Total Candidates", String.valueOf(authManager.getCandidates().size())});
        rows.add(new String[]{"Total Recruiters", String.valueOf(authManager.getRecruiters().size())});
        rows.add(new String[]{"Total Jobs", String.valueOf(allJobs.size())});
        rows.add(new String[]{"Active Jobs", String.valueOf(activeJobs)});
        rows.add(new String[]{"Total Applications", String.valueOf(allApps.size())});
        rows.add(new String[]{"Shortlisted Candidates", String.valueOf(shortlisted)});
        rows.add(new String[]{"Selected Candidates", String.valueOf(selected)});
        rows.add(new String[]{"Rejected Candidates", String.valueOf(rejected)});
        rows.add(new String[]{"Selection Ratio", String.format("%.1f%%", calculateSelectionRatio())});
        rows.add(new String[]{"Total Interviews", String.valueOf(allInterviews.size())});
        rows.add(new String[]{"Interview Success Ratio", String.format("%.1f%%", calculateInterviewSuccessRatio())});
        return rows;
    }

    public void printExecutiveSummary() {
        ArrayList<Job> allJobs = jobManager.getAllJobs();
        ArrayList<Application> allApps = applicationManager.getAllApplications();
        ArrayList<Interview> allInterviews = interviewManager.getAllInterviews();
        ArrayList<Candidate> candidates = authManager.getCandidates();
        ArrayList<Recruiter> recruiters = authManager.getRecruiters();

        int activeJobsCount = 0;
        for (Job job : allJobs) {
            if (job.isActive()) activeJobsCount++;
        }
        int closedJobsCount = allJobs.size() - activeJobsCount;

        int appliedCount = 0;
        int shortlistedCount = 0;
        int interviewScheduledCount = 0;
        int selectedCount = 0;
        int rejectedCount = 0;

        for (Application app : allApps) {
            if (app.getStatus() == ApplicationStatus.APPLIED || app.getStatus() == ApplicationStatus.UNDER_REVIEW) {
                appliedCount++;
            } else if (app.getStatus() == ApplicationStatus.SHORTLISTED) {
                shortlistedCount++;
            } else if (app.getStatus() == ApplicationStatus.INTERVIEW_SCHEDULED) {
                interviewScheduledCount++;
            } else if (app.getStatus() == ApplicationStatus.SELECTED) {
                selectedCount++;
            } else if (app.getStatus() == ApplicationStatus.REJECTED) {
                rejectedCount++;
            }
        }

        ConsoleUI.printHeader("Nexcruit System Recruitment Executive Summary");
        System.out.printf("  Total Registered Users      : %d%n", authManager.getAllUsers().size());
        System.out.printf("  Total Registered Candidates : %d%n", candidates.size());
        System.out.printf("  Total Registered Recruiters : %d%n", recruiters.size());
        System.out.printf("  Total Jobs Posted           : %d (Active: %d | Closed: %d)%n",
                allJobs.size(), activeJobsCount, closedJobsCount);
        System.out.printf("  Total Applications Received : %d%n", allApps.size());
        ConsoleUI.printDivider();
        System.out.println("  APPLICATION PIPELINE BREAKDOWN:");
        System.out.printf("    - Applied / Under Screening: %d%n", appliedCount);
        System.out.printf("    - Shortlisted Candidates   : %d%n", shortlistedCount);
        System.out.printf("    - Interview Scheduled      : %d%n", interviewScheduledCount);
        System.out.printf("    - Selected (Offers Made)   : %d%n", selectedCount);
        System.out.printf("    - Rejected / Ineligible    : %d%n", rejectedCount);
        ConsoleUI.printDivider();
        System.out.printf("  Overall Selection Ratio      : %.1f%%%n", calculateSelectionRatio());
        System.out.printf("  Total Interviews Scheduled   : %d (Pass Ratio: %.1f%%)%n",
                allInterviews.size(), calculateInterviewSuccessRatio());
        if (quizManager != null) {
            System.out.printf("  Smart Prep Quiz Attempts     : %d%n", quizManager.getAllResults().size());
        }
        ConsoleUI.printDivider();
    }

    public void printJobWiseReport() {
        ArrayList<Job> jobs = jobManager.getAllJobs();
        ConsoleUI.printHeader("Job-Wise Recruitment Performance & Popularity Report");

        if (jobs.isEmpty()) {
            System.out.println("No jobs currently posted in the system.");
            return;
        }

        // Sort jobs by application volume (most popular first) using Stream API
        List<Job> sortedByPopularity = jobs.stream()
                .sorted((j1, j2) -> Integer.compare(
                        applicationManager.getApplicationsByJob(j2.getJobId()).size(),
                        applicationManager.getApplicationsByJob(j1.getJobId()).size()))
                .collect(Collectors.toList());

        System.out.printf("%-10s | %-26s | %-10s | %-11s | %-8s | %-8s | %-9s%n",
                "Job ID", "Job Title", "Total Apps", "Shortlisted", "Selected", "Rejected", "Avg Match");
        ConsoleUI.printDivider();

        for (Job job : sortedByPopularity) {
            ArrayList<Application> apps = applicationManager.getApplicationsByJob(job.getJobId());
            int total = apps.size();
            int shortlisted = 0;
            int selected = 0;
            int rejected = 0;
            double sumScores = 0.0;

            for (Application a : apps) {
                sumScores += a.getMatchScore();
                if (a.getStatus() == ApplicationStatus.SHORTLISTED) {
                    shortlisted++;
                } else if (a.getStatus() == ApplicationStatus.SELECTED) {
                    selected++;
                } else if (a.getStatus() == ApplicationStatus.REJECTED) {
                    rejected++;
                }
            }

            double avgScore = (total > 0) ? (sumScores / total) : 0.0;
            String shortTitle = job.getTitle();
            if (shortTitle.length() > 26) {
                shortTitle = shortTitle.substring(0, 23) + "...";
            }

            System.out.printf("%-10s | %-26s | %-10d | %-11d | %-8d | %-8d | %6.1f%%%n",
                    job.getJobId(), shortTitle, total, shortlisted, selected, rejected, avgScore);
        }
        ConsoleUI.printDivider();
        Job mostPopular = sortedByPopularity.get(0);
        int topApps = applicationManager.getApplicationsByJob(mostPopular.getJobId()).size();
        System.out.println(" Most Popular Job: [" + mostPopular.getJobId() + "] " + mostPopular.getTitle()
                + " (" + topApps + " application(s))");
        ConsoleUI.printDivider();
    }

    public void printRecruiterReport(String recruiterId) {
        ArrayList<Job> recruiterJobs = jobManager.getJobsByRecruiter(recruiterId);
        ArrayList<Interview> recruiterInterviews = interviewManager.getInterviewsByRecruiter(recruiterId);

        ConsoleUI.printHeader("Recruiter Performance Summary [" + recruiterId + "]");
        System.out.println("Total Jobs Posted         : " + recruiterJobs.size());

        int totalApplications = 0;
        int totalShortlisted = 0;
        int totalSelected = 0;

        for (Job job : recruiterJobs) {
            ArrayList<Application> apps = applicationManager.getApplicationsByJob(job.getJobId());
            totalApplications += apps.size();
            for (Application a : apps) {
                if (a.getStatus() == ApplicationStatus.SHORTLISTED || a.getStatus() == ApplicationStatus.INTERVIEW_SCHEDULED) {
                    totalShortlisted++;
                }
                if (a.getStatus() == ApplicationStatus.SELECTED) {
                    totalSelected++;
                }
            }
        }

        double successRatio = (totalApplications > 0)
                ? Math.round((((double) totalSelected / totalApplications) * 100.0) * 10.0) / 10.0
                : 0.0;

        System.out.println("Total Applications Handled: " + totalApplications);
        System.out.println("Candidates Shortlisted    : " + totalShortlisted);
        System.out.println("Candidates Selected       : " + totalSelected);
        System.out.printf("Recruitment Success Ratio : %.1f%%%n", successRatio);
        System.out.println("Total Interviews Logged   : " + recruiterInterviews.size());
        ConsoleUI.printDivider();
    }

    /**
     * Candidate-wise analytics covering application history, match scores, interviews, and Smart Prep scores.
     */
    public void printCandidateReport(String candidateId) {
        User u = authManager.getUserById(candidateId);
        if (!(u instanceof Candidate)) {
            ConsoleUI.printError("Candidate ID not found: " + candidateId);
            return;
        }
        Candidate cand = (Candidate) u;
        ArrayList<Application> apps = applicationManager.getApplicationsByCandidate(candidateId);
        ArrayList<Interview> interviews = interviewManager.getInterviewsByCandidate(candidateId);

        ConsoleUI.printHeader("Candidate Analytics Report | " + cand.getName() + " (" + candidateId + ")");
        System.out.printf(" Education: %s | CGPA: %.2f | Exp: %d yr(s)%n",
                cand.getEducation(), cand.getCgpa(), cand.getExperienceYears());
        System.out.println(" Skills   : " + String.join(", ", cand.getSkills()));
        ConsoleUI.printDivider();

        System.out.println(" APPLICATION HISTORY (" + apps.size() + "):");
        if (apps.isEmpty()) {
            System.out.println("   No applications submitted.");
        } else {
            for (Application a : apps) {
                System.out.printf("   - %s | Job: %-8s | Match: %5.1f%% | Status: %s%n",
                        a.getApplicationId(), a.getJobId(), a.getMatchScore(), a.getStatus().name());
            }
        }

        System.out.println("\n INTERVIEW PERFORMANCE (" + interviews.size() + "):");
        if (interviews.isEmpty()) {
            System.out.println("   No interviews logged yet.");
        } else {
            for (Interview i : interviews) {
                System.out.printf("   - %s | Job: %-8s | Round: %-16s | Rating: %2d/10 | Status: %s%n",
                        i.getInterviewId(), i.getJobId(), i.getRound().name(), i.getPerformanceRating(), i.getStatus().name());
            }
        }

        if (quizManager != null) {
            ArrayList<PreparationResult> preps = quizManager.getResultsByCandidate(candidateId);
            System.out.println("\n SMART INTERVIEW PREPARATION PERFORMANCE (" + preps.size() + " attempt(s)):");
            if (preps.isEmpty()) {
                System.out.println("   No preparation quiz attempts yet.");
            } else {
                for (PreparationResult pr : preps) {
                    System.out.printf("   - %s | Job: %-8s | Round: %-18s | Score: %.1f%% (%s)%n",
                            pr.getResultId(), pr.getJobId(), pr.getRound().name(), pr.getPercentage(), pr.getPerformanceLevel());
                }
            }
        }
        ConsoleUI.printDivider();
    }

    /**
     * Skill Analytics using TreeMap, HashMap, and Stream sorting.
     */
    public void printSkillAnalytics() {
        TreeMap<String, Integer> demandedSkills = new TreeMap<String, Integer>(String.CASE_INSENSITIVE_ORDER);
        TreeMap<String, Integer> candidateSkills = new TreeMap<String, Integer>(String.CASE_INSENSITIVE_ORDER);

        for (Job j : jobManager.getAllJobs()) {
            for (String sk : j.getRequiredSkills()) {
                String clean = sk.trim();
                demandedSkills.put(clean, demandedSkills.getOrDefault(clean, 0) + 1);
            }
        }
        for (Candidate c : authManager.getCandidates()) {
            for (String sk : c.getSkills()) {
                String clean = sk.trim();
                candidateSkills.put(clean, candidateSkills.getOrDefault(clean, 0) + 1);
            }
        }

        ConsoleUI.printHeader("Skill Demand & Talent Supply Analytics");
        System.out.println(" MOST DEMANDED SKILLS ACROSS JOB OPENINGS:");
        if (demandedSkills.isEmpty()) {
            System.out.println("   No job skills recorded.");
        } else {
            demandedSkills.entrySet().stream()
                    .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()))
                    .limit(10)
                    .forEach(e -> System.out.printf("   - %-20s : %d job posting(s)%n", e.getKey(), e.getValue()));
        }

        System.out.println("\n MOST COMMON CANDIDATE SKILLS:");
        if (candidateSkills.isEmpty()) {
            System.out.println("   No candidate skills recorded.");
        } else {
            candidateSkills.entrySet().stream()
                    .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()))
                    .limit(10)
                    .forEach(e -> System.out.printf("   - %-20s : %d candidate(s)%n", e.getKey(), e.getValue()));
        }
        ConsoleUI.printDivider();
    }

    /**
     * Interview Analytics breakdown using Stream filtering.
     */
    public void printInterviewAnalytics() {
        ArrayList<Interview> all = interviewManager.getAllInterviews();
        long scheduled = all.stream().filter(i -> i.getStatus() == InterviewStatus.SCHEDULED).count();
        long completed = all.stream().filter(i -> i.getStatus() == InterviewStatus.COMPLETED).count();
        long passed = all.stream().filter(i -> i.getStatus() == InterviewStatus.PASSED).count();
        long failed = all.stream().filter(i -> i.getStatus() == InterviewStatus.FAILED).count();
        long cancelled = all.stream().filter(i -> i.getStatus() == InterviewStatus.CANCELLED).count();

        double avgRating = all.stream()
                .filter(i -> i.getPerformanceRating() > 0)
                .mapToInt(Interview::getPerformanceRating)
                .average()
                .orElse(0.0);

        ConsoleUI.printHeader("Interview Pipeline & Performance Analytics");
        System.out.println("  Total Interviews Logged : " + all.size());
        System.out.println("  Pending / Scheduled     : " + scheduled);
        System.out.println("  Completed (Awaiting)    : " + completed);
        System.out.println("  Passed (Selected)       : " + passed);
        System.out.println("  Failed (Rejected)       : " + failed);
        System.out.println("  Cancelled               : " + cancelled);
        System.out.printf("  Interview Success Ratio : %.1f%%%n", calculateInterviewSuccessRatio());
        System.out.printf("  Average Panel Rating    : %.1f / 10.0%n", avgRating);
        ConsoleUI.printDivider();
    }
}
