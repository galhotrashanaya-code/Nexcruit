package prep;

import jobs.Job;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;

/**
 * Reusable Question Bank organized by Skill Tag and Interview Round.
 * Demonstrates HashMap<String, ArrayList<Question>> and Multidimensional Arrays.
 * Module 3 Owner: Shanaya
 */
public class QuestionBank implements Serializable {
    private static final long serialVersionUID = 1L;

    private final ArrayList<Question> allQuestions;
    private final HashMap<String, ArrayList<Question>> questionsBySkill;

    public QuestionBank() {
        this.allQuestions = new ArrayList<Question>();
        this.questionsBySkill = new HashMap<String, ArrayList<Question>>();
        seedDefaultQuestions();
    }

    public void addQuestion(Question q) {
        if (q == null) return;
        allQuestions.add(q);
        String key = q.getSkillTag().trim().toLowerCase();
        questionsBySkill.computeIfAbsent(key, k -> new ArrayList<Question>()).add(q);
    }

    /**
     * Retrieves relevant questions based on candidate's target Job required skills and chosen PrepRound.
     */
    public ArrayList<Question> getQuestionsForJobAndRound(Job job, PrepRound round, int maxQuestions) {
        LinkedHashSet<Question> selected = new LinkedHashSet<Question>();
        ArrayList<String> jobSkills = (job != null && job.getRequiredSkills() != null)
                ? job.getRequiredSkills()
                : new ArrayList<String>();

        // 1. Prioritize questions matching BOTH the job's required skills AND the selected round
        for (Question q : allQuestions) {
            if (q.getRound() == round && matchesAnySkill(q.getSkillTag(), jobSkills)) {
                selected.add(q);
            }
        }

        // 2. Add questions matching the selected round
        for (Question q : allQuestions) {
            if (selected.size() >= maxQuestions) break;
            if (q.getRound() == round) {
                selected.add(q);
            }
        }

        // 3. Top up with matching skill questions if round pool is smaller than maxQuestions
        for (Question q : allQuestions) {
            if (selected.size() >= maxQuestions) break;
            if (matchesAnySkill(q.getSkillTag(), jobSkills)) {
                selected.add(q);
            }
        }

        ArrayList<Question> result = new ArrayList<Question>();
        for (Question q : selected) {
            if (result.size() >= maxQuestions) break;
            result.add(q);
        }
        return result;
    }

    private boolean matchesAnySkill(String skillTag, ArrayList<String> jobSkills) {
        if (skillTag == null || jobSkills == null) return false;
        String tag = skillTag.trim().toLowerCase();
        for (String js : jobSkills) {
            String clean = js.trim().toLowerCase();
            if (clean.contains(tag) || tag.contains(clean)) {
                return true;
            }
            if ((clean.contains("java") || clean.contains("spring")) && (tag.equals("java") || tag.equals("oop"))) {
                return true;
            }
            if ((clean.contains("sql") || clean.contains("db")) && (tag.equals("sql") || tag.equals("jdbc"))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Builds a multidimensional array [roundIndex][metricColumn] showing question distribution.
     * Concept used: Multidimensional Arrays (String[][]).
     */
    public String[][] buildQuestionCoverageMatrix() {
        PrepRound[] rounds = PrepRound.values();
        String[][] matrix = new String[rounds.length][3];
        for (int i = 0; i < rounds.length; i++) {
            int count = 0;
            LinkedHashSet<String> tags = new LinkedHashSet<String>();
            for (Question q : allQuestions) {
                if (q.getRound() == rounds[i]) {
                    count++;
                    tags.add(q.getSkillTag());
                }
            }
            matrix[i][0] = rounds[i].name();
            matrix[i][1] = String.valueOf(count);
            matrix[i][2] = String.join(", ", tags);
        }
        return matrix;
    }

    public ArrayList<Question> getAllQuestions() {
        return new ArrayList<Question>(allQuestions);
    }

    private void seedDefaultQuestions() {
        // --- JAVA & OOP (TECHNICAL_ROUND & SKILL_BASED_ROUND) ---
        addQuestion(new Question("Q-101", "OOP", PrepRound.TECHNICAL_ROUND,
                "What is Inheritance in Java?",
                new String[]{
                        "A mechanism where a child class acquires properties and methods of a parent class",
                        "A way to hide private variables inside a method",
                        "A feature used only to connect MySQL databases",
                        "A compiler optimization for integer loops"
                }, 0, "Inheritance allows code reuse using the 'extends' keyword.", 2));

        addQuestion(new Question("Q-102", "OOP", PrepRound.TECHNICAL_ROUND,
                "What best describes Runtime Polymorphism in Java?",
                new String[]{
                        "Declaring multiple private constructors",
                        "Method overriding where a subclass provides its own implementation of a parent method",
                        "Using static variables inside an interface",
                        "Converting int to double automatically"
                }, 1, "Runtime polymorphism (dynamic method dispatch) happens via method overriding.", 2));

        addQuestion(new Question("Q-103", "Java", PrepRound.TECHNICAL_ROUND,
                "What is the key difference between ArrayList and LinkedList in Java?",
                new String[]{
                        "ArrayList uses a dynamic array (fast random access); LinkedList uses a doubly-linked list (fast insert/delete)",
                        "LinkedList cannot store String objects",
                        "ArrayList is synchronized by default while LinkedList is not",
                        "ArrayList uses FIFO ordering exclusively while LinkedList does not"
                }, 0, "ArrayList has O(1) index lookup via backing array; LinkedList uses node pointers.", 2));

        addQuestion(new Question("Q-104", "Java", PrepRound.TECHNICAL_ROUND,
                "Why is exception handling used in Java?",
                new String[]{
                        "To eliminate all syntax errors before compiling",
                        "To handle runtime errors gracefully so the program does not crash unexpectedly",
                        "To increase the JVM heap memory limit",
                        "To automatically save files to disk"
                }, 1, "try-catch-finally handles runtime exceptions gracefully and keeps application flow intact.", 2));

        addQuestion(new Question("Q-105", "Java", PrepRound.SKILL_BASED_ROUND,
                "Which keyword is used in Java when a class implements an Interface?",
                new String[]{"extends", "inherits", "implements", "overrides"}, 2,
                "Classes use 'implements' for interfaces and 'extends' for superclasses.", 2));

        addQuestion(new Question("Q-106", "Java", PrepRound.SKILL_BASED_ROUND,
                "Which collection automatically guarantees NO duplicate elements and sorted natural order?",
                new String[]{"ArrayList", "HashMap", "TreeSet", "LinkedList"}, 2,
                "TreeSet implements NavigableSet and keeps unique elements sorted.", 2));

        addQuestion(new Question("Q-107", "Spring Boot", PrepRound.SKILL_BASED_ROUND,
                "What is the primary purpose of Dependency Injection in Spring Boot?",
                new String[]{
                        "Eliminating need for a JVM",
                        "Allowing the framework to manage and inject object dependencies for loose coupling",
                        "Encrypting SQL queries automatically",
                        "Replacing Java interfaces with raw pointers"
                }, 1, "Dependency Injection promotes loose coupling and easier unit testing.", 2));

        addQuestion(new Question("Q-108", "Git", PrepRound.SKILL_BASED_ROUND,
                "Which Git command creates a new branch and switches to it immediately?",
                new String[]{"git merge", "git checkout -b <branch>", "git pull origin", "git reset --soft"}, 1,
                "'git checkout -b <branch>' (or 'git switch -c') creates and switches in one step.", 2));

        addQuestion(new Question("Q-109", "Docker", PrepRound.SKILL_BASED_ROUND,
                "What is a Docker Container?",
                new String[]{
                        "A lightweight, standalone executable package that includes app code and dependencies",
                        "A relational database index",
                        "A Java exception subclass",
                        "A network firewall rule"
                }, 0, "Containers package code and runtime dependencies consistently across environments.", 2));

        addQuestion(new Question("Q-110", "Python", PrepRound.SKILL_BASED_ROUND,
                "Which Python data structure is mutable and preserves insertion order?",
                new String[]{"tuple", "frozenset", "list", "int"}, 2,
                "Python lists are ordered and mutable, whereas tuples are immutable.", 2));

        addQuestion(new Question("Q-111", "Data Structures", PrepRound.TECHNICAL_ROUND,
                "Which data structure processes elements in FIFO (First-In, First-Out) order?",
                new String[]{"Stack", "Queue", "Binary Search Tree", "HashSet"}, 1,
                "Queues follow First-In, First-Out semantics (used in task/application processing queues).", 2));

        // --- DATABASE / SQL & JDBC ROUND ---
        addQuestion(new Question("Q-201", "JDBC", PrepRound.DATABASE_SQL_ROUND,
                "What is JDBC in Java?",
                new String[]{
                        "Java Database Connectivity - a standard API for connecting and executing queries on relational databases",
                        "Java Desktop Compiler",
                        "JSON Data Binding Connector",
                        "Java Distributed Cache Builder"
                }, 0, "JDBC provides Connection, PreparedStatement, and ResultSet to interact with databases like MySQL.", 2));

        addQuestion(new Question("Q-202", "SQL", PrepRound.DATABASE_SQL_ROUND,
                "What is the difference between a Primary Key and a Foreign Key?",
                new String[]{
                        "Primary Key uniquely identifies each row in a table; Foreign Key links a row to another table's Primary Key",
                        "Primary Key can contain duplicate NULLs while Foreign Key cannot",
                        "Foreign Key is only for sorting strings alphabetically",
                        "There is no difference; both terms mean the same constraint"
                }, 0, "Primary Key enforces uniqueness; Foreign Key enforces referential integrity across tables.", 2));

        addQuestion(new Question("Q-203", "JDBC", PrepRound.DATABASE_SQL_ROUND,
                "Why is PreparedStatement preferred over Statement in JDBC?",
                new String[]{
                        "It skips closing database connections",
                        "It precompiles SQL and prevents SQL Injection attacks using parameterized '?' placeholders",
                        "It converts binary files into CSV automatically",
                        "It disables transactions completely"
                }, 1, "PreparedStatement escapes parameters safely and improves performance via query precompilation.", 2));

        addQuestion(new Question("Q-204", "SQL", PrepRound.DATABASE_SQL_ROUND,
                "Which SQL clause filters groups created by GROUP BY?",
                new String[]{"WHERE", "ORDER BY", "HAVING", "DISTINCT"}, 2,
                "WHERE filters rows before grouping; HAVING filters aggregated groups after GROUP BY.", 2));

        addQuestion(new Question("Q-205", "SQL", PrepRound.DATABASE_SQL_ROUND,
                "Which JDBC method guarantees that multiple SQL updates succeed together or fail together?",
                new String[]{
                        "connection.setAutoCommit(false) with commit() / rollback()",
                        "statement.getFetchSize()",
                        "resultSet.next()",
                        "driverManager.getLoginTimeout()"
                }, 0, "Manual commit mode wraps multiple operations in an atomic database transaction.", 2));

        // --- HR ROUND ---
        addQuestion(new Question("Q-301", "HR", PrepRound.HR_ROUND,
                "When asked about a past team conflict in an HR interview, what is the best approach?",
                new String[]{
                        "Blame teammates completely to protect yourself",
                        "Use the STAR method (Situation, Task, Action, Result) focusing on constructive resolution",
                        "Say you have never disagreed with anyone ever",
                        "Avoid answering and change the topic"
                }, 1, "Recruiters look for maturity, accountability, and structured problem solving via STAR.", 2));

        addQuestion(new Question("Q-302", "HR", PrepRound.HR_ROUND,
                "How should you describe your biggest weakness in an HR round?",
                new String[]{
                        "Claim you have zero weaknesses",
                        "Share a genuine non-fatal area you actively improved with concrete steps",
                        "Mention missing deadlines repeatedly without trying to fix it",
                        "Give a joke answer"
                }, 1, "Self-awareness paired with actionable growth shows professionalism.", 2));

        addQuestion(new Question("Q-303", "HR", PrepRound.HR_ROUND,
                "Why do interviewers ask 'Why do you want to join our company?'",
                new String[]{
                        "To check if you researched the role, company mission, and how your skills add value",
                        "To negotiate lower salary",
                        "Only as an icebreaker with zero evaluation impact",
                        "To verify your college roll number"
                }, 0, "Demonstrating alignment between company goals and your skills signals genuine motivation.", 2));

        addQuestion(new Question("Q-304", "HR", PrepRound.HR_ROUND,
                "How should you handle tight deadlines on multiple deliverables?",
                new String[]{
                        "Ignore smaller tasks completely",
                        "Prioritize by impact/urgency, communicate proactively with stakeholders, and track progress",
                        "Wait until the final hour before starting",
                        "Stop testing your code to save time"
                }, 1, "Prioritization and transparent communication prevent surprises under pressure.", 2));
    }
}
