package jobs;

import exceptions.InvalidInputException;
import utils.InputValidator;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Manages the lifecycle of job vacancies, advanced searching/filtering, sorting, and candidate favourite jobs.
 * Module 2 Owner: Himani
 *
 * Concepts used:
 * - LinkedHashMap, HashMap, LinkedHashSet, TreeSet, ArrayList
 * - Comparable and Comparator with Lambda Expressions
 * - Stream API (filter, map, sorted, distinct, limit, skip)
 */
public class JobManager implements Serializable {
    private static final long serialVersionUID = 1L;

    private LinkedHashMap<String, Job> jobsMap;
    private HashMap<String, LinkedHashSet<String>> favouriteJobsByCandidate;
    private int jobCounter;

    public JobManager() {
        this.jobsMap = new LinkedHashMap<String, Job>();
        this.favouriteJobsByCandidate = new HashMap<String, LinkedHashSet<String>>();
        this.jobCounter = 101;
    }

    private void ensureFavouritesInitialized() {
        if (favouriteJobsByCandidate == null) {
            favouriteJobsByCandidate = new HashMap<String, LinkedHashSet<String>>();
        }
    }

    public Job createJob(String recruiterId, String title, String company,
                         String description, ArrayList<String> requiredSkills,
                         double minCgpa, int minExperience, String location)
            throws InvalidInputException {

        if (!InputValidator.isNonEmpty(title)) {
            throw new InvalidInputException("Job title cannot be empty.");
        }
        if (!InputValidator.isNonEmpty(company)) {
            throw new InvalidInputException("Company name cannot be empty.");
        }
        if (!InputValidator.isValidCgpa(minCgpa)) {
            throw new InvalidInputException("Minimum CGPA must be between 0.0 and 10.0.");
        }
        if (!InputValidator.isValidExperience(minExperience)) {
            throw new InvalidInputException("Minimum experience must be between 0 and 50 years.");
        }
        if (requiredSkills == null || requiredSkills.isEmpty()) {
            throw new InvalidInputException("At least one required skill must be specified.");
        }

        String jobId = "JOB-" + jobCounter++;
        Job job = new Job(jobId, recruiterId, title.trim(), company.trim(),
                description != null ? description.trim() : "",
                requiredSkills, minCgpa, minExperience,
                (location != null && !location.trim().isEmpty()) ? location.trim() : "Remote / Hybrid");

        jobsMap.put(jobId, job);
        return job;
    }

    public boolean updateJob(String jobId, String title, String description,
                             ArrayList<String> requiredSkills, double minCgpa,
                             int minExperience, String location, boolean active)
            throws InvalidInputException {

        Job job = getJobById(jobId);
        if (job == null) {
            return false;
        }

        if (!InputValidator.isNonEmpty(title)) {
            throw new InvalidInputException("Job title cannot be empty.");
        }
        if (!InputValidator.isValidCgpa(minCgpa)) {
            throw new InvalidInputException("Minimum CGPA must be between 0.0 and 10.0.");
        }
        if (!InputValidator.isValidExperience(minExperience)) {
            throw new InvalidInputException("Minimum experience must be between 0 and 50 years.");
        }

        job.setTitle(title.trim());
        job.setDescription(description != null ? description.trim() : "");
        if (requiredSkills != null && !requiredSkills.isEmpty()) {
            job.setRequiredSkills(requiredSkills);
        }
        job.setMinCgpa(minCgpa);
        job.setMinExperience(minExperience);
        if (location != null && !location.trim().isEmpty()) {
            job.setLocation(location.trim());
        }
        job.setActive(active);
        return true;
    }

    public boolean deleteJob(String jobId) {
        Job job = getJobById(jobId);
        if (job != null) {
            job.setActive(false);
            return true;
        }
        return false;
    }

    public Job getJobById(String jobId) {
        if (jobId == null) return null;
        return jobsMap.get(jobId.trim().toUpperCase());
    }

    public ArrayList<Job> getAllJobs() {
        return new ArrayList<Job>(jobsMap.values());
    }

    public ArrayList<Job> getActiveJobs() {
        List<Job> active = jobsMap.values().stream()
                .filter(Job::isActive)
                .collect(Collectors.toList());
        return new ArrayList<Job>(active);
    }

    public ArrayList<Job> getJobsByRecruiter(String recruiterId) {
        if (recruiterId == null) return new ArrayList<Job>();
        List<Job> result = jobsMap.values().stream()
                .filter(j -> recruiterId.equalsIgnoreCase(j.getRecruiterId()))
                .collect(Collectors.toList());
        return new ArrayList<Job>(result);
    }

    // =========================================================================
    // NEW FEATURE A: ADVANCED JOB SEARCH & FILTERING (Stream API + Lambdas)
    // =========================================================================

    /**
     * Multi-filter job search supporting title, company, location, required skill,
     * and maximum eligible CGPA cutoff simultaneously using Stream filter().
     */
    public ArrayList<Job> searchJobs(String titleQuery, String companyQuery,
                                     String locationQuery, String skillQuery,
                                     Double maxMinCgpa, boolean activeOnly) {

        String cleanTitle = (titleQuery != null) ? titleQuery.trim().toLowerCase() : "";
        String cleanCompany = (companyQuery != null) ? companyQuery.trim().toLowerCase() : "";
        String cleanLocation = (locationQuery != null) ? locationQuery.trim().toLowerCase() : "";
        String cleanSkill = (skillQuery != null) ? skillQuery.trim().toLowerCase() : "";

        List<Job> matches = jobsMap.values().stream()
                .filter(job -> !activeOnly || job.isActive())
                .filter(job -> cleanTitle.isEmpty() ||
                        (job.getTitle() != null && job.getTitle().toLowerCase().contains(cleanTitle)))
                .filter(job -> cleanCompany.isEmpty() ||
                        (job.getCompany() != null && job.getCompany().toLowerCase().contains(cleanCompany)))
                .filter(job -> cleanLocation.isEmpty() ||
                        (job.getLocation() != null && job.getLocation().toLowerCase().contains(cleanLocation)))
                .filter(job -> cleanSkill.isEmpty() ||
                        job.getRequiredSkills().stream()
                                .anyMatch(s -> s.toLowerCase().contains(cleanSkill)))
                .filter(job -> maxMinCgpa == null || job.getMinCgpa() <= maxMinCgpa)
                .collect(Collectors.toList());

        return new ArrayList<Job>(matches);
    }

    /**
     * Paginates active jobs using Stream skip() and limit().
     */
    public ArrayList<Job> getJobsPage(int pageNumber, int pageSize) {
        if (pageNumber < 1 || pageSize < 1) {
            return new ArrayList<Job>();
        }
        long offset = (long) (pageNumber - 1) * pageSize;
        List<Job> page = getActiveJobs().stream()
                .sorted()
                .skip(offset)
                .limit(pageSize)
                .collect(Collectors.toList());
        return new ArrayList<Job>(page);
    }

    /**
     * Extracts all unique demanded skills sorted alphabetically using Stream map(), distinct(), sorted(), and TreeSet.
     */
    public TreeSet<String> getAllDistinctRequiredSkills() {
        List<String> distinctSorted = jobsMap.values().stream()
                .filter(Job::isActive)
                .flatMap(j -> j.getRequiredSkills().stream())
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .sorted(String::compareToIgnoreCase)
                .collect(Collectors.toList());
        return new TreeSet<String>(distinctSorted);
    }

    // =========================================================================
    // NEW FEATURE B: JOB SORTING (Comparable & Comparator Lambdas)
    // =========================================================================

    public ArrayList<Job> sortJobsAlphabetically(ArrayList<Job> source) {
        ArrayList<Job> copy = new ArrayList<Job>(source != null ? source : getActiveJobs());
        Collections.sort(copy); // Uses Job.compareTo (Comparable)
        return copy;
    }

    public ArrayList<Job> sortJobsByPostedDate(ArrayList<Job> source, boolean newestFirst) {
        ArrayList<Job> copy = new ArrayList<Job>(source != null ? source : getActiveJobs());
        Comparator<Job> byDate = (j1, j2) -> {
            String d1 = j1.getPostedDate() != null ? j1.getPostedDate() : "";
            String d2 = j2.getPostedDate() != null ? j2.getPostedDate() : "";
            return newestFirst ? d2.compareTo(d1) : d1.compareTo(d2);
        };
        copy.sort(byDate);
        return copy;
    }

    public ArrayList<Job> sortJobsByMinCgpa(ArrayList<Job> source, boolean ascending) {
        ArrayList<Job> copy = new ArrayList<Job>(source != null ? source : getActiveJobs());
        List<Job> sorted = copy.stream()
                .sorted((j1, j2) -> ascending
                        ? Double.compare(j1.getMinCgpa(), j2.getMinCgpa())
                        : Double.compare(j2.getMinCgpa(), j1.getMinCgpa()))
                .collect(Collectors.toList());
        return new ArrayList<Job>(sorted);
    }

    // =========================================================================
    // NEW FEATURE C: FAVOURITE JOBS (Per Candidate, LinkedHashSet prevents duplicates)
    // =========================================================================

    public boolean addFavouriteJob(String candidateId, String jobId) throws InvalidInputException {
        ensureFavouritesInitialized();
        if (!InputValidator.isNonEmpty(candidateId) || !InputValidator.isNonEmpty(jobId)) {
            throw new InvalidInputException("Candidate ID and Job ID cannot be empty.");
        }
        Job target = getJobById(jobId);
        if (target == null) {
            throw new InvalidInputException("Job ID not found: " + jobId);
        }

        String candKey = candidateId.trim().toUpperCase();
        String jobKey = target.getJobId();
        LinkedHashSet<String> favs = favouriteJobsByCandidate.computeIfAbsent(candKey, k -> new LinkedHashSet<String>());
        return favs.add(jobKey); // Returns false if already in favourites
    }

    public boolean removeFavouriteJob(String candidateId, String jobId) {
        ensureFavouritesInitialized();
        if (candidateId == null || jobId == null) {
            return false;
        }
        String candKey = candidateId.trim().toUpperCase();
        String jobKey = jobId.trim().toUpperCase();
        LinkedHashSet<String> favs = favouriteJobsByCandidate.get(candKey);
        if (favs == null) {
            return false;
        }
        return favs.remove(jobKey);
    }

    public boolean isJobFavourited(String candidateId, String jobId) {
        ensureFavouritesInitialized();
        if (candidateId == null || jobId == null) return false;
        LinkedHashSet<String> favs = favouriteJobsByCandidate.get(candidateId.trim().toUpperCase());
        return favs != null && favs.contains(jobId.trim().toUpperCase());
    }

    public ArrayList<Job> getFavouriteJobs(String candidateId) {
        ensureFavouritesInitialized();
        ArrayList<Job> result = new ArrayList<Job>();
        if (candidateId == null) return result;
        LinkedHashSet<String> favIds = favouriteJobsByCandidate.get(candidateId.trim().toUpperCase());
        if (favIds == null) return result;

        for (String jId : favIds) {
            Job j = getJobById(jId);
            if (j != null) {
                result.add(j);
            }
        }
        return result;
    }

    public HashMap<String, LinkedHashSet<String>> getAllFavouritesMap() {
        ensureFavouritesInitialized();
        HashMap<String, LinkedHashSet<String>> copy = new HashMap<String, LinkedHashSet<String>>();
        for (Map.Entry<String, LinkedHashSet<String>> entry : favouriteJobsByCandidate.entrySet()) {
            copy.put(entry.getKey(), new LinkedHashSet<String>(entry.getValue()));
        }
        return copy;
    }

    public void restoreFavourites(Map<String, LinkedHashSet<String>> loadedFavs) {
        ensureFavouritesInitialized();
        favouriteJobsByCandidate.clear();
        if (loadedFavs == null) return;
        for (Map.Entry<String, LinkedHashSet<String>> entry : loadedFavs.entrySet()) {
            if (entry.getValue() != null) {
                favouriteJobsByCandidate.put(entry.getKey(), new LinkedHashSet<String>(entry.getValue()));
            }
        }
    }

    public void restoreJobs(Collection<Job> loadedJobs) {
        jobsMap.clear();
        if (loadedJobs == null) return;

        for (Job j : loadedJobs) {
            jobsMap.put(j.getJobId(), j);
            try {
                String[] parts = j.getJobId().split("-");
                if (parts.length == 2) {
                    int num = Integer.parseInt(parts[1]);
                    if (num >= jobCounter) {
                        jobCounter = num + 1;
                    }
                }
            } catch (NumberFormatException ignored) {
            }
        }
    }
}
