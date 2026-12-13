package matching;

import applications.Application;
import applications.ApplicationManager;
import auth.AuthManager;
import auth.Candidate;
import jobs.Job;
import notifications.NotificationManager;
import utils.ApplicationStatus;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.stream.Collectors;

/**
 * Core Matching Engine implementation for Nexcruit.
 * Module 3 Owner: Shanaya
 *
 * Concepts used:
 * - Interface implementation (implements Matchable)
 * - PriorityQueue + Comparator (for candidate ranking and Top-N extraction)
 * - Stream API & Lambda Expressions (filter, limit)
 * - StringBuilder (skill-wise breakdown and explanations)
 * - Strict CGPA Eligibility Gate
 */
public class MatchEngine implements Matchable, Serializable {
    private static final long serialVersionUID = 1L;

    @Override
    public double calculateMatchScore(Candidate candidate, Job job) {
        if (candidate == null || job == null) {
            return 0.0;
        }

        ArrayList<String> requiredSkills = job.getRequiredSkills();
        if (requiredSkills == null || requiredSkills.isEmpty()) {
            return 100.0;
        }

        ArrayList<String> matched = getMatchedSkills(candidate, job);
        int matchedCount = matched.size();
        int totalRequired = requiredSkills.size();

        double percentage = ((double) matchedCount / totalRequired) * 100.0;
        return Math.round(percentage * 10.0) / 10.0;
    }

    @Override
    public boolean checkCgpaEligibility(Candidate candidate, Job job) {
        if (candidate == null || job == null) {
            return false;
        }
        return candidate.getCgpa() >= job.getMinCgpa();
    }

    @Override
    public ArrayList<String> getMatchedSkills(Candidate candidate, Job job) {
        ArrayList<String> matched = new ArrayList<String>();
        if (candidate == null || job == null) {
            return matched;
        }

        ArrayList<String> candidateSkills = candidate.getSkills();
        ArrayList<String> requiredSkills = job.getRequiredSkills();

        if (candidateSkills == null || requiredSkills == null) {
            return matched;
        }

        for (String req : requiredSkills) {
            for (String candSkill : candidateSkills) {
                if (req.equalsIgnoreCase(candSkill.trim())) {
                    matched.add(req);
                    break;
                }
            }
        }
        return matched;
    }

    @Override
    public ArrayList<String> getMissingSkills(Candidate candidate, Job job) {
        ArrayList<String> missing = new ArrayList<String>();
        if (job == null) {
            return missing;
        }

        ArrayList<String> requiredSkills = job.getRequiredSkills();
        if (requiredSkills == null) {
            return missing;
        }

        ArrayList<String> matched = getMatchedSkills(candidate, job);

        for (String req : requiredSkills) {
            boolean isFound = false;
            for (String m : matched) {
                if (req.equalsIgnoreCase(m)) {
                    isFound = true;
                    break;
                }
            }
            if (!isFound) {
                missing.add(req);
            }
        }
        return missing;
    }

    @Override
    public double calculateWeightedScore(Candidate candidate, Job job) {
        if (candidate == null || job == null) {
            return 0.0;
        }
        double[] parts = computeWeightedComponents(candidate, job);
        double totalScore = parts[0] + parts[1] + parts[2] + parts[3];
        return Math.round(totalScore * 10.0) / 10.0;
    }

    private double[] computeWeightedComponents(Candidate candidate, Job job) {
        // 1. Skills portion (50%)
        double matchPercent = calculateMatchScore(candidate, job);
        double skillsPortion = Math.round(((matchPercent / 100.0) * 50.0) * 10.0) / 10.0;

        // 2. CGPA portion (25%)
        double cgpa = candidate.getCgpa();
        if (cgpa > 10.0) cgpa = 10.0;
        if (cgpa < 0.0) cgpa = 0.0;
        double cgpaPortion = Math.round(((cgpa / 10.0) * 25.0) * 10.0) / 10.0;

        // 3. Education portion (15%)
        double educationPortion = 10.0;
        String edu = candidate.getEducation();
        if (edu != null) {
            String lowerEdu = edu.toLowerCase();
            if (lowerEdu.contains("ph.d") || lowerEdu.contains("doctorate")) {
                educationPortion = 15.0;
            } else if (lowerEdu.contains("m.tech") || lowerEdu.contains("ms") || lowerEdu.contains("mca") || lowerEdu.contains("master")) {
                educationPortion = 14.0;
            } else if (lowerEdu.contains("b.tech") || lowerEdu.contains("be") || lowerEdu.contains("bca") || lowerEdu.contains("bachelor") || lowerEdu.contains("bs")) {
                educationPortion = 12.5;
            }
        }

        // 4. Experience portion (10%)
        double expPortion = 10.0;
        if (job.getMinExperience() > 0) {
            double ratio = (double) candidate.getExperienceYears() / job.getMinExperience();
            if (ratio > 1.0) ratio = 1.0;
            expPortion = Math.round((ratio * 10.0) * 10.0) / 10.0;
        }

        return new double[]{skillsPortion, cgpaPortion, educationComponentRound(educationPortion), expPortion};
    }

    private double educationComponentRound(double val) {
        return Math.round(val * 10.0) / 10.0;
    }

    public CandidateMatchResult evaluateCandidate(Candidate candidate, Job job, Application application) {
        double matchScore = calculateMatchScore(candidate, job);
        boolean cgpaEligible = checkCgpaEligibility(candidate, job);
        ArrayList<String> matched = getMatchedSkills(candidate, job);
        ArrayList<String> missing = getMissingSkills(candidate, job);
        double[] parts = computeWeightedComponents(candidate, job);
        double weightedScore = Math.round((parts[0] + parts[1] + parts[2] + parts[3]) * 10.0) / 10.0;

        if (application != null) {
            application.setMatchScore(matchScore);
            application.setCgpaEligible(cgpaEligible);
            if (!cgpaEligible) {
                application.setRemarks("Ineligible: Candidate CGPA (" + candidate.getCgpa() + ") below min requirement (" + job.getMinCgpa() + ")");
            } else {
                application.setRemarks("Evaluated: " + matchScore + "% skill match (" + matched.size() + "/" + job.getRequiredSkills().size() + " matched), Weighted: " + weightedScore + "/100");
            }
        }

        return new CandidateMatchResult(candidate, application, job, matchScore, cgpaEligible,
                matched, missing, weightedScore, parts[0], parts[1], parts[2], parts[3]);
    }

    public ArrayList<CandidateMatchResult> evaluateJobApplications(Job job, ArrayList<Application> applications, AuthManager authManager) {
        ArrayList<CandidateMatchResult> results = new ArrayList<CandidateMatchResult>();
        if (job == null || applications == null || authManager == null) {
            return results;
        }

        for (Application app : applications) {
            Candidate candidate = (Candidate) authManager.getUserById(app.getCandidateId());
            if (candidate != null) {
                results.add(evaluateCandidate(candidate, job, app));
            }
        }
        return results;
    }

    /**
     * Comparator for candidate ranking:
     * 1. CGPA-eligible candidates come before ineligible candidates.
     * 2. Higher skill match % comes first.
     * 3. Higher weighted score comes first (tie-breaker for equal match %).
     * 4. Higher CGPA comes first.
     * 5. Higher experience comes first.
     * 6. Alphabetical by name.
     */
    public Comparator<CandidateMatchResult> getRankingComparator() {
        return (r1, r2) -> {
            if (r1.isCgpaEligible() && !r2.isCgpaEligible()) {
                return -1;
            }
            if (!r1.isCgpaEligible() && r2.isCgpaEligible()) {
                return 1;
            }
            int matchCmp = Double.compare(r2.getMatchPercentage(), r1.getMatchPercentage());
            if (matchCmp != 0) {
                return matchCmp;
            }
            int weightedCmp = Double.compare(r2.getWeightedScore(), r1.getWeightedScore());
            if (weightedCmp != 0) {
                return weightedCmp;
            }
            int cgpaCmp = Double.compare(r2.getCandidate().getCgpa(), r1.getCandidate().getCgpa());
            if (cgpaCmp != 0) {
                return cgpaCmp;
            }
            int expCmp = Integer.compare(r2.getCandidate().getExperienceYears(), r1.getCandidate().getExperienceYears());
            if (expCmp != 0) {
                return expCmp;
            }
            return r1.getCandidate().getName().compareToIgnoreCase(r2.getCandidate().getName());
        };
    }

    /**
     * Ranks all candidates using PriorityQueue and Comparator.
     */
    public ArrayList<CandidateMatchResult> rankCandidates(ArrayList<CandidateMatchResult> results) {
        ArrayList<CandidateMatchResult> sortedList = new ArrayList<CandidateMatchResult>();
        if (results == null || results.isEmpty()) {
            return sortedList;
        }

        PriorityQueue<CandidateMatchResult> pq = new PriorityQueue<CandidateMatchResult>(getRankingComparator());
        pq.addAll(results);
        while (!pq.isEmpty()) {
            sortedList.add(pq.poll());
        }
        return sortedList;
    }

    /**
     * Extracts Top N eligible candidates (default Top 5) using Stream filter() + PriorityQueue ranking.
     * Strictly excludes candidates who fail mandatory CGPA eligibility.
     */
    public ArrayList<CandidateMatchResult> getTopEligibleCandidates(ArrayList<CandidateMatchResult> results, int topN) {
        if (results == null || results.isEmpty() || topN <= 0) {
            return new ArrayList<CandidateMatchResult>();
        }
        ArrayList<CandidateMatchResult> ranked = rankCandidates(results);
        List<CandidateMatchResult> topEligible = ranked.stream()
                .filter(CandidateMatchResult::isCgpaEligible)
                .limit(topN)
                .collect(Collectors.toList());
        return new ArrayList<CandidateMatchResult>(topEligible);
    }

    /**
     * Builds a skill-wise matching breakdown report using StringBuilder.
     */
    public String generateSkillWiseBreakdown(CandidateMatchResult result) {
        if (result == null) return "";
        StringBuilder sb = new StringBuilder();
        sb.append("--------------------------------------------------------------------------------\n");
        sb.append(" SKILL-WISE MATCHING BREAKDOWN : ").append(result.getCandidate().getName())
          .append(" (").append(result.getCandidate().getUserId()).append(")\n");
        sb.append("--------------------------------------------------------------------------------\n");
        for (String skill : result.getJob().getRequiredSkills()) {
            boolean hasSkill = false;
            for (String m : result.getMatchedSkills()) {
                if (m.equalsIgnoreCase(skill)) {
                    hasSkill = true;
                    break;
                }
            }
            sb.append(String.format("  - %-22s : %s%n", skill, (hasSkill ? "[MATCHED]" : "[MISSING]")));
        }
        sb.append(result.buildExplanation()).append("\n");
        sb.append("--------------------------------------------------------------------------------");
        return sb.toString();
    }

    public ArrayList<CandidateMatchResult> shortlistCandidates(Job job, ArrayList<CandidateMatchResult> rankedResults,
                                                              double cutoffScore, ApplicationManager applicationManager) {
        return shortlistCandidates(job, rankedResults, cutoffScore, applicationManager, null);
    }

    public ArrayList<CandidateMatchResult> shortlistCandidates(Job job, ArrayList<CandidateMatchResult> rankedResults,
                                                              double cutoffScore, ApplicationManager applicationManager,
                                                              NotificationManager notificationManager) {
        ArrayList<CandidateMatchResult> shortlisted = new ArrayList<CandidateMatchResult>();

        for (CandidateMatchResult result : rankedResults) {
            if (!result.isCgpaEligible()) {
                if (result.getApplication() != null && applicationManager != null) {
                    applicationManager.updateStatus(result.getApplication().getApplicationId(),
                            ApplicationStatus.REJECTED,
                            "Disqualified: CGPA (" + result.getCandidate().getCgpa() + ") below min required (" + job.getMinCgpa() + ")");
                    if (notificationManager != null) {
                        notificationManager.addNotification(result.getCandidate().getUserId(),
                                "Application Update (" + job.getJobId() + ")",
                                "Application for " + job.getTitle() + " did not meet minimum CGPA cutoff (" + job.getMinCgpa() + ").");
                    }
                }
                continue;
            }

            if (result.getMatchPercentage() >= cutoffScore) {
                shortlisted.add(result);
                if (result.getApplication() != null && applicationManager != null) {
                    applicationManager.updateStatus(result.getApplication().getApplicationId(),
                            ApplicationStatus.SHORTLISTED,
                            "Shortlisted: Match " + result.getMatchPercentage() + "%, Weighted " + result.getWeightedScore() + "/100");
                    if (notificationManager != null) {
                        notificationManager.addNotification(result.getCandidate().getUserId(),
                                "Shortlisted for " + job.getTitle() + "!",
                                "Congratulations! You are shortlisted for " + job.getJobId() +
                                ". Smart Interview Preparation is now unlocked in your Candidate Portal.");
                    }
                }
            }
        }

        return shortlisted;
    }
}
