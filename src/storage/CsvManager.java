package storage;

import applications.Application;
import applications.ApplicationManager;
import auth.AuthManager;
import auth.Candidate;
import auth.User;
import exceptions.DuplicateApplicationException;
import exceptions.InvalidInputException;
import interviews.Interview;
import interviews.InterviewManager;
import jobs.Job;
import jobs.JobManager;
import prep.PreparationResult;
import prep.QuizManager;
import reports.ReportManager;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;

/**
 * Handles CSV Import and Export for Nexcruit entities and reports.
 * Module 4 Owner: Sanchi
 *
 * Concepts used:
 * - Character Streams: FileReader, FileWriter, BufferedReader, BufferedWriter
 * - Byte Streams: FileInputStream, FileOutputStream (for file verification & byte copy)
 * - Input Validation, Duplicate prevention, Exception Handling
 */
public class CsvManager {

    private static final String EXPORT_DIR = "exports";

    public static class ImportResult {
        private int successCount = 0;
        private int failureCount = 0;
        private final ArrayList<String> errorMessages = new ArrayList<String>();

        public void recordSuccess() { successCount++; }

        public void recordFailure(String reason) {
            failureCount++;
            errorMessages.add(reason);
        }

        public int getSuccessCount() { return successCount; }
        public int getFailureCount() { return failureCount; }
        public ArrayList<String> getErrorMessages() { return errorMessages; }
    }

    public CsvManager() {
        File dir = new File(EXPORT_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    // =========================================================================
    // CSV IMPORT OPERATIONS (BufferedReader + FileReader)
    // =========================================================================

    /**
     * Imports Candidates from CSV format:
     * name,email,password,phone,education,cgpa,experienceYears,skills(pipe '|' separated)
     */
    public ImportResult importCandidatesFromCsv(String filePath, AuthManager authManager) {
        ImportResult result = new ImportResult();
        File file = new File(filePath);
        if (!file.exists()) {
            result.recordFailure("File not found: " + filePath);
            return result;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNo = 0;
            while ((line = br.readLine()) != null) {
                lineNo++;
                if (line.trim().isEmpty()) continue;
                if (lineNo == 1 && line.toLowerCase().startsWith("name,")) {
                    continue; // Skip header row
                }

                String[] cols = parseCsvLine(line);
                if (cols.length < 7) {
                    result.recordFailure("Line " + lineNo + ": Expected at least 7 columns.");
                    continue;
                }

                try {
                    String name = cols[0].trim();
                    String email = cols[1].trim();
                    String password = cols[2].trim();
                    String phone = cols[3].trim();
                    String education = cols[4].trim();
                    double cgpa = Double.parseDouble(cols[5].trim());
                    int exp = Integer.parseInt(cols[6].trim());
                    ArrayList<String> skills = new ArrayList<String>();
                    if (cols.length >= 8 && !cols[7].trim().isEmpty()) {
                        for (String sk : cols[7].split("\\|")) {
                            if (!sk.trim().isEmpty()) skills.add(sk.trim());
                        }
                    }

                    authManager.registerCandidate(name, email, password, phone, education, cgpa, exp, skills);
                    result.recordSuccess();
                } catch (NumberFormatException e) {
                    result.recordFailure("Line " + lineNo + ": Invalid number format for CGPA/Experience.");
                } catch (InvalidInputException e) {
                    result.recordFailure("Line " + lineNo + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            result.recordFailure("I/O Error reading CSV: " + e.getMessage());
        }
        return result;
    }

    /**
     * Imports Jobs from CSV format:
     * recruiterId,title,company,description,skills(pipe '|' separated),minCgpa,minExperience,location
     */
    public ImportResult importJobsFromCsv(String filePath, JobManager jobManager) {
        ImportResult result = new ImportResult();
        File file = new File(filePath);
        if (!file.exists()) {
            result.recordFailure("File not found: " + filePath);
            return result;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNo = 0;
            while ((line = br.readLine()) != null) {
                lineNo++;
                if (line.trim().isEmpty()) continue;
                if (lineNo == 1 && line.toLowerCase().startsWith("recruiterid,")) {
                    continue;
                }

                String[] cols = parseCsvLine(line);
                if (cols.length < 8) {
                    result.recordFailure("Line " + lineNo + ": Expected 8 columns.");
                    continue;
                }

                try {
                    String recruiterId = cols[0].trim();
                    String title = cols[1].trim();
                    String company = cols[2].trim();
                    String description = cols[3].trim();
                    ArrayList<String> skills = new ArrayList<String>();
                    for (String sk : cols[4].split("\\|")) {
                        if (!sk.trim().isEmpty()) skills.add(sk.trim());
                    }
                    double minCgpa = Double.parseDouble(cols[5].trim());
                    int minExp = Integer.parseInt(cols[6].trim());
                    String location = cols[7].trim();

                    jobManager.createJob(recruiterId, title, company, description, skills, minCgpa, minExp, location);
                    result.recordSuccess();
                } catch (NumberFormatException e) {
                    result.recordFailure("Line " + lineNo + ": Invalid numeric CGPA/Experience value.");
                } catch (InvalidInputException e) {
                    result.recordFailure("Line " + lineNo + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            result.recordFailure("I/O Error reading CSV: " + e.getMessage());
        }
        return result;
    }

    /**
     * Imports Applications from CSV format:
     * candidateId,jobId
     */
    public ImportResult importApplicationsFromCsv(String filePath, ApplicationManager appManager,
                                                  AuthManager authManager, JobManager jobManager) {
        ImportResult result = new ImportResult();
        File file = new File(filePath);
        if (!file.exists()) {
            result.recordFailure("File not found: " + filePath);
            return result;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNo = 0;
            while ((line = br.readLine()) != null) {
                lineNo++;
                if (line.trim().isEmpty()) continue;
                if (lineNo == 1 && line.toLowerCase().startsWith("candidateid,")) {
                    continue;
                }

                String[] cols = parseCsvLine(line);
                if (cols.length < 2) {
                    result.recordFailure("Line " + lineNo + ": Expected candidateId,jobId.");
                    continue;
                }

                String candId = cols[0].trim().toUpperCase();
                String jobId = cols[1].trim().toUpperCase();

                User u = authManager.getUserById(candId);
                if (!(u instanceof Candidate)) {
                    result.recordFailure("Line " + lineNo + ": Candidate ID not found: " + candId);
                    continue;
                }
                if (jobManager.getJobById(jobId) == null) {
                    result.recordFailure("Line " + lineNo + ": Job ID not found: " + jobId);
                    continue;
                }

                try {
                    appManager.applyForJob(candId, jobId);
                    result.recordSuccess();
                } catch (DuplicateApplicationException | InvalidInputException e) {
                    result.recordFailure("Line " + lineNo + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            result.recordFailure("I/O Error reading CSV: " + e.getMessage());
        }
        return result;
    }

    // =========================================================================
    // CSV EXPORT OPERATIONS (BufferedWriter + FileWriter)
    // =========================================================================

    public boolean exportCandidatesToCsv(String filePath, AuthManager authManager) throws IOException {
        ensureParentExists(filePath);
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(filePath))) {
            bw.write("UserID,Name,Email,Phone,Education,CGPA,ExperienceYears,Skills,Active");
            bw.newLine();
            for (Candidate c : authManager.getCandidates()) {
                bw.write(String.join(",",
                        escapeCsv(c.getUserId()),
                        escapeCsv(c.getName()),
                        escapeCsv(c.getEmail()),
                        escapeCsv(c.getPhone()),
                        escapeCsv(c.getEducation()),
                        String.format("%.2f", c.getCgpa()),
                        String.valueOf(c.getExperienceYears()),
                        escapeCsv(String.join("|", c.getSkills())),
                        String.valueOf(c.isActive())));
                bw.newLine();
            }
        }
        return true;
    }

    public boolean exportJobWiseApplicationsToCsv(String filePath, JobManager jobManager,
                                                  ApplicationManager appManager, AuthManager authManager) throws IOException {
        ensureParentExists(filePath);
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(filePath))) {
            bw.write("ApplicationID,JobID,JobTitle,Company,CandidateID,CandidateName,MatchScore,CgpaEligible,Status,Date,Remarks");
            bw.newLine();
            for (Job job : jobManager.getAllJobs()) {
                for (Application app : appManager.getApplicationsByJob(job.getJobId())) {
                    User u = authManager.getUserById(app.getCandidateId());
                    String candName = (u != null) ? u.getName() : "Unknown";
                    bw.write(String.join(",",
                            escapeCsv(app.getApplicationId()),
                            escapeCsv(job.getJobId()),
                            escapeCsv(job.getTitle()),
                            escapeCsv(job.getCompany()),
                            escapeCsv(app.getCandidateId()),
                            escapeCsv(candName),
                            String.format("%.1f", app.getMatchScore()),
                            String.valueOf(app.isCgpaEligible()),
                            escapeCsv(app.getStatus().name()),
                            escapeCsv(app.getApplicationDate()),
                            escapeCsv(app.getRemarks())));
                    bw.newLine();
                }
            }
        }
        return true;
    }

    public boolean exportInterviewsToCsv(String filePath, InterviewManager interviewManager) throws IOException {
        ensureParentExists(filePath);
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(filePath))) {
            bw.write("InterviewID,ApplicationID,CandidateID,JobID,RecruiterID,Round,ScheduledDateTime,Mode,Status,Rating,Feedback");
            bw.newLine();
            for (Interview i : interviewManager.getAllInterviews()) {
                bw.write(String.join(",",
                        escapeCsv(i.getInterviewId()),
                        escapeCsv(i.getApplicationId()),
                        escapeCsv(i.getCandidateId()),
                        escapeCsv(i.getJobId()),
                        escapeCsv(i.getRecruiterId()),
                        escapeCsv(i.getRound().name()),
                        escapeCsv(i.getScheduledDateTime()),
                        escapeCsv(i.getMode()),
                        escapeCsv(i.getStatus().name()),
                        String.valueOf(i.getPerformanceRating()),
                        escapeCsv(i.getFeedback())));
                bw.newLine();
            }
        }
        return true;
    }

    public boolean exportPreparationResultsToCsv(String filePath, QuizManager quizManager) throws IOException {
        ensureParentExists(filePath);
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(filePath))) {
            bw.write("ResultID,CandidateID,JobID,JobTitle,Round,TotalQ,Correct,Marks,MaxMarks,Percentage,PerformanceLevel,WeakSkills,AttemptDateTime");
            bw.newLine();
            for (PreparationResult pr : quizManager.getAllResults()) {
                bw.write(String.join(",",
                        escapeCsv(pr.getResultId()),
                        escapeCsv(pr.getCandidateId()),
                        escapeCsv(pr.getJobId()),
                        escapeCsv(pr.getJobTitle()),
                        escapeCsv(pr.getRound().name()),
                        String.valueOf(pr.getTotalQuestions()),
                        String.valueOf(pr.getCorrectAnswers()),
                        String.valueOf(pr.getMarksObtained()),
                        String.valueOf(pr.getMaxMarks()),
                        String.format("%.1f", pr.getPercentage()),
                        escapeCsv(pr.getPerformanceLevel()),
                        escapeCsv(String.join("|", pr.getWeakSkills())),
                        escapeCsv(pr.getAttemptDateTime())));
                bw.newLine();
            }
        }
        return true;
    }

    public boolean exportRecruitmentStatsToCsv(String filePath, ReportManager reportManager) throws IOException {
        ensureParentExists(filePath);
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(filePath))) {
            bw.write("Metric,Value");
            bw.newLine();
            for (String[] row : reportManager.buildSummaryRows()) {
                bw.write(escapeCsv(row[0]) + "," + escapeCsv(row[1]));
                bw.newLine();
            }
        }
        return true;
    }

    /**
     * Copies any exported CSV using raw byte streams (FileInputStream / FileOutputStream).
     */
    public boolean copyFileByteStream(String sourcePath, String destPath) throws IOException {
        ensureParentExists(destPath);
        byte[] buffer = new byte[4096];
        try (FileInputStream fis = new FileInputStream(sourcePath);
             FileOutputStream fos = new FileOutputStream(destPath)) {
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
            }
            fos.flush();
        }
        return true;
    }

    public void createSampleCsvTemplates() throws IOException {
        ensureParentExists(EXPORT_DIR + File.separator + "sample_candidates.csv");
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(EXPORT_DIR + File.separator + "sample_candidates.csv"))) {
            bw.write("name,email,password,phone,education,cgpa,experienceYears,skills");
            bw.newLine();
            bw.write("Neha Kapoor,neha.csv@gmail.com,neha123,9876541230,B.Tech CSE,8.7,1,Java|SQL|Spring Boot");
            bw.newLine();
            bw.write("Rohan Verma,rohan.csv@gmail.com,rohan123,9123456700,MCA,7.9,2,Java|JDBC|Git");
            bw.newLine();
        }
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(EXPORT_DIR + File.separator + "sample_jobs.csv"))) {
            bw.write("recruiterId,title,company,description,skills,minCgpa,minExperience,location");
            bw.newLine();
            bw.write("REC-101,Java Microservices Intern,TechCorp Solutions,Build REST APIs,Java|Spring Boot|SQL,7.5,0,Hybrid");
            bw.newLine();
        }
    }

    private void ensureParentExists(String filePath) {
        File f = new File(filePath);
        File parent = f.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
    }

    private String escapeCsv(String val) {
        if (val == null) return "";
        String cleaned = val.replace("\"", "\"\"");
        if (cleaned.contains(",") || cleaned.contains("\"") || cleaned.contains("\n")) {
            return "\"" + cleaned + "\"";
        }
        return cleaned;
    }

    private String[] parseCsvLine(String line) {
        ArrayList<String> tokens = new ArrayList<String>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '\"') {
                    current.append('\"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                tokens.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        tokens.add(current.toString());
        return tokens.toArray(new String[0]);
    }
}
