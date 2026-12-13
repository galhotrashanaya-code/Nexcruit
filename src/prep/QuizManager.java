package prep;

import applications.ApplicationManager;
import auth.Candidate;
import exceptions.IneligibleCandidateException;
import exceptions.InvalidInputException;
import jobs.Job;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Collectors;

/**
 * Manages Smart Interview Preparation quizzes, shortlist-only access control,
 * and candidate preparation attempt history.
 * Module 3 Owner: Shanaya
 */
public class QuizManager implements Serializable {
    private static final long serialVersionUID = 1L;

    private QuestionBank questionBank;
    private ArrayList<PreparationResult> preparationHistory;
    private int resultCounter;

    public QuizManager() {
        this.questionBank = new QuestionBank();
        this.preparationHistory = new ArrayList<PreparationResult>();
        this.resultCounter = 101;
    }

    /**
     * Access Rule: Only shortlisted candidates (or candidates with scheduled/selected interviews)
     * may access interview preparation for that specific job.
     */
    public boolean canAccessPreparation(String candidateId, String jobId, ApplicationManager appManager) {
        if (candidateId == null || jobId == null || appManager == null) {
            return false;
        }
        return appManager.isCandidateShortlistedForJob(candidateId, jobId);
    }

    public PreparationResult startInteractivePreparation(Candidate candidate, Job job, PrepRound round,
                                                         ApplicationManager appManager, Scanner scanner)
            throws IneligibleCandidateException, InvalidInputException {
        if (candidate == null || job == null) {
            throw new InvalidInputException("Candidate and Job cannot be null.");
        }
        if (!canAccessPreparation(candidate.getUserId(), job.getJobId(), appManager)) {
            throw new IneligibleCandidateException("Access denied: Smart Interview Preparation for "
                    + job.getJobId() + " is restricted to SHORTLISTED candidates only.");
        }

        ArrayList<Question> questions = questionBank.getQuestionsForJobAndRound(job, round, 5);
        if (questions.isEmpty()) {
            throw new InvalidInputException("No preparation questions available for round: " + round.name());
        }

        String resId = "PREP-" + resultCounter++;
        Quiz quiz = new Quiz();
        PreparationResult result = quiz.conductInteractiveQuiz(resId, candidate, job, round, questions, scanner);
        preparationHistory.add(result);
        return result;
    }

    public PreparationResult recordEvaluatedQuiz(Candidate candidate, Job job, PrepRound round,
                                                 ApplicationManager appManager,
                                                 List<Question> questions, List<Integer> answers)
            throws IneligibleCandidateException {
        if (!canAccessPreparation(candidate.getUserId(), job.getJobId(), appManager)) {
            throw new IneligibleCandidateException("Only shortlisted candidates can access Smart Interview Preparation.");
        }
        String resId = "PREP-" + resultCounter++;
        Quiz quiz = new Quiz();
        PreparationResult result = quiz.evaluateAnswers(resId, candidate, job, round, questions, answers);
        preparationHistory.add(result);
        return result;
    }

    public ArrayList<PreparationResult> getResultsByCandidate(String candidateId) {
        if (candidateId == null) return new ArrayList<PreparationResult>();
        List<PreparationResult> list = preparationHistory.stream()
                .filter(r -> candidateId.equalsIgnoreCase(r.getCandidateId()))
                .collect(Collectors.toList());
        return new ArrayList<PreparationResult>(list);
    }

    public ArrayList<PreparationResult> getResultsByJob(String jobId) {
        if (jobId == null) return new ArrayList<PreparationResult>();
        List<PreparationResult> list = preparationHistory.stream()
                .filter(r -> jobId.equalsIgnoreCase(r.getJobId()))
                .collect(Collectors.toList());
        return new ArrayList<PreparationResult>(list);
    }

    public LinkedHashSet<String> getWeakSkillsAcrossAttempts(String candidateId) {
        LinkedHashSet<String> weak = new LinkedHashSet<String>();
        for (PreparationResult r : getResultsByCandidate(candidateId)) {
            weak.addAll(r.getWeakSkills());
        }
        return weak;
    }

    public QuestionBank getQuestionBank() {
        return questionBank;
    }

    public ArrayList<PreparationResult> getAllResults() {
        return new ArrayList<PreparationResult>(preparationHistory);
    }

    public void restoreResults(Collection<PreparationResult> loaded) {
        preparationHistory.clear();
        if (loaded == null) return;
        for (PreparationResult r : loaded) {
            preparationHistory.add(r);
            try {
                String[] parts = r.getResultId().split("-");
                if (parts.length == 2) {
                    int num = Integer.parseInt(parts[1]);
                    if (num >= resultCounter) {
                        resultCounter = num + 1;
                    }
                }
            } catch (NumberFormatException ignored) {
            }
        }
    }
}
