package prep;

import auth.Candidate;
import jobs.Job;
import utils.ConsoleUI;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Scanner;

/**
 * Interactive Terminal Quiz runner and automatic answer evaluator.
 * Displays one question at a time, validates answers, computes marks, and displays solutions.
 * Module 3 Owner: Shanaya
 */
public class Quiz {

    /**
     * Runs an interactive console quiz session with the candidate.
     */
    public PreparationResult conductInteractiveQuiz(String resultId, Candidate candidate, Job job,
                                                    PrepRound round, ArrayList<Question> questions,
                                                    Scanner scanner) {
        ArrayList<Integer> userChoices = new ArrayList<Integer>();
        System.out.println("\n================================================================================");
        System.out.println(" STARTING INTERVIEW PREP QUIZ | JOB: " + job.getTitle() + " (" + job.getJobId() + ")");
        System.out.println(" ROUND: " + round.getDescription());
        System.out.println(" TOTAL QUESTIONS: " + questions.size());
        System.out.println("================================================================================");

        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            System.out.println("\nQuestion " + (i + 1) + " of " + questions.size()
                    + " [Skill: " + q.getSkillTag() + " | Marks: " + q.getMarks() + "]");
            System.out.println(q.getQuestionText());
            String[] opts = q.getOptions();
            for (int j = 0; j < opts.length; j++) {
                System.out.println("  " + (j + 1) + ". " + opts[j]);
            }
            int choice = ConsoleUI.readInt(scanner, "Select your answer [1-" + opts.length + "]: ", 1, opts.length);
            userChoices.add(choice);
        }

        PreparationResult result = evaluateAnswers(resultId, candidate, job, round, questions, userChoices);

        // Display Correct Answers & Explanations after quiz submission
        System.out.println("\n--------------------------------------------------------------------------------");
        System.out.println(" ANSWER KEY & EXPLANATIONS");
        System.out.println("--------------------------------------------------------------------------------");
        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            int chosen = userChoices.get(i);
            boolean correct = q.isCorrectChoice(chosen);
            System.out.println("Q" + (i + 1) + ": " + (correct ? "[CORRECT]" : "[INCORRECT]"));
            System.out.println("  Your Answer   : " + chosen + ") " + q.getOptions()[chosen - 1]);
            if (!correct) {
                System.out.println("  Correct Answer: " + q.getCorrectOptionText());
            }
            System.out.println("  Explanation   : " + q.getExplanation());
        }

        result.displayPerformanceReport();
        return result;
    }

    /**
     * Evaluates submitted choices deterministically (reused by both interactive quiz and automated tests).
     */
    public PreparationResult evaluateAnswers(String resultId, Candidate candidate, Job job,
                                             PrepRound round, List<Question> questions,
                                             List<Integer> userChoices) {
        int totalQ = (questions != null) ? questions.size() : 0;
        int correctCount = 0;
        int marksObtained = 0;
        int maxMarks = 0;
        HashMap<String, int[]> skillStats = new HashMap<String, int[]>();

        for (int i = 0; i < totalQ; i++) {
            Question q = questions.get(i);
            int chosen = (userChoices != null && i < userChoices.size()) ? userChoices.get(i) : -1;
            maxMarks += q.getMarks();

            int[] stats = skillStats.computeIfAbsent(q.getSkillTag(), k -> new int[]{0, 0});
            stats[1] += 1; // total for skill

            if (q.isCorrectChoice(chosen)) {
                correctCount++;
                marksObtained += q.getMarks();
                stats[0] += 1; // correct for skill
            }
        }

        return new PreparationResult(
                resultId,
                candidate.getUserId(),
                job.getJobId(),
                job.getTitle(),
                round,
                totalQ,
                correctCount,
                marksObtained,
                maxMarks,
                skillStats
        );
    }
}
