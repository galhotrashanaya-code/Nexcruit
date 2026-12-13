package prep;

import java.io.Serializable;

/**
 * Represents a multiple-choice interview preparation question tagged by skill and round.
 * Module 3 Owner: Shanaya
 */
public class Question implements Serializable {
    private static final long serialVersionUID = 1L;

    private String questionId;
    private String skillTag;
    private PrepRound round;
    private String questionText;
    private String[] options;
    private int correctOptionIndex; // 0-based index (0..3)
    private String explanation;
    private int marks;

    public Question(String questionId, String skillTag, PrepRound round,
                    String questionText, String[] options, int correctOptionIndex,
                    String explanation, int marks) {
        this.questionId = questionId;
        this.skillTag = skillTag;
        this.round = round;
        this.questionText = questionText;
        this.options = (options != null) ? options : new String[0];
        this.correctOptionIndex = correctOptionIndex;
        this.explanation = explanation;
        this.marks = marks;
    }

    public boolean isCorrectChoice(int oneBasedChoice) {
        return (oneBasedChoice - 1) == correctOptionIndex;
    }

    public String getCorrectOptionText() {
        if (correctOptionIndex >= 0 && correctOptionIndex < options.length) {
            return (correctOptionIndex + 1) + ") " + options[correctOptionIndex];
        }
        return "N/A";
    }

    public String getQuestionId() {
        return questionId;
    }

    public String getSkillTag() {
        return skillTag;
    }

    public PrepRound getRound() {
        return round;
    }

    public String getQuestionText() {
        return questionText;
    }

    public String[] getOptions() {
        return options;
    }

    public int getCorrectOptionIndex() {
        return correctOptionIndex;
    }

    public String getExplanation() {
        return explanation;
    }

    public int getMarks() {
        return marks;
    }
}
