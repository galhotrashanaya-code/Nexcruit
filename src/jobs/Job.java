package jobs;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;

/**
 * Represents a Job Vacancy posted by a Recruiter.
 * Implements Comparable<Job> for alphabetical sorting by title.
 */
public class Job implements Comparable<Job>, Serializable {
    private static final long serialVersionUID = 1L;

    private String jobId;
    private String recruiterId;
    private String title;
    private String company;
    private String description;
    private ArrayList<String> requiredSkills;
    private double minCgpa;
    private int minExperience;
    private String location;
    private boolean active;
    private String postedDate;

    public Job(String jobId, String recruiterId, String title, String company,
               String description, ArrayList<String> requiredSkills, double minCgpa,
               int minExperience, String location) {
        this.jobId = jobId;
        this.recruiterId = recruiterId;
        this.title = title;
        this.company = company;
        this.description = description;
        if (requiredSkills != null) {
            this.requiredSkills = new ArrayList<String>(requiredSkills);
        } else {
            this.requiredSkills = new ArrayList<String>();
        }
        this.minCgpa = minCgpa;
        this.minExperience = minExperience;
        this.location = location;
        this.active = true;
        this.postedDate = LocalDate.now().toString();
    }

    public void displaySummary() {
        System.out.printf("[%s] %-25s | Company: %-16s | Loc: %-14s | Min CGPA: %-4.2f | Status: %s%n",
                jobId,
                title.length() > 25 ? title.substring(0, 22) + "..." : title,
                company.length() > 16 ? company.substring(0, 13) + "..." : company,
                (location != null && location.length() > 14 ? location.substring(0, 11) + "..." : (location != null ? location : "Remote")),
                minCgpa,
                (active ? "ACTIVE" : "CLOSED"));
    }

    public void displayDetails() {
        System.out.println("================================================================================");
        System.out.println(" Job ID           : " + jobId);
        System.out.println(" Job Title        : " + title);
        System.out.println(" Company          : " + company);
        System.out.println(" Location         : " + location);
        System.out.println(" Recruiter ID     : " + recruiterId);
        System.out.println(" Posted Date      : " + postedDate);
        System.out.println(" Job Status       : " + (active ? "ACTIVE (Accepting Applications)" : "CLOSED"));
        System.out.printf(" Mandatory Min CGPA: %.2f / 10.0%n", minCgpa);
        System.out.println(" Min Experience   : " + minExperience + " year(s)");
        System.out.println(" Required Skills  : " + String.join(", ", requiredSkills));
        System.out.println(" Job Description  : " + description);
        System.out.println("================================================================================");
    }

    /**
     * Natural sorting order (Comparable): Alphabetically by Job Title, then by Job ID.
     */
    @Override
    public int compareTo(Job other) {
        if (other == null) {
            return 1;
        }
        int titleCmp = (this.title != null ? this.title : "")
                .compareToIgnoreCase(other.title != null ? other.title : "");
        if (titleCmp != 0) {
            return titleCmp;
        }
        return (this.jobId != null ? this.jobId : "")
                .compareToIgnoreCase(other.jobId != null ? other.jobId : "");
    }

    public String getJobId() {
        return jobId;
    }

    public void setJobId(String jobId) {
        this.jobId = jobId;
    }

    public String getRecruiterId() {
        return recruiterId;
    }

    public void setRecruiterId(String recruiterId) {
        this.recruiterId = recruiterId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCompany() {
        return company;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ArrayList<String> getRequiredSkills() {
        return new ArrayList<String>(requiredSkills);
    }

    public void setRequiredSkills(ArrayList<String> requiredSkills) {
        if (requiredSkills != null) {
            this.requiredSkills = new ArrayList<String>(requiredSkills);
        } else {
            this.requiredSkills = new ArrayList<String>();
        }
    }

    public double getMinCgpa() {
        return minCgpa;
    }

    public void setMinCgpa(double minCgpa) {
        this.minCgpa = minCgpa;
    }

    public int getMinExperience() {
        return minExperience;
    }

    public void setMinExperience(int minExperience) {
        this.minExperience = minExperience;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getPostedDate() {
        return postedDate;
    }

    public void setPostedDate(String postedDate) {
        this.postedDate = postedDate;
    }

    @Override
    public String toString() {
        return jobId + " - " + title + " at " + company + " (" + (active ? "Open" : "Closed") + ")";
    }
}
