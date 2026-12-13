package auth;

import java.util.ArrayList;
import java.util.HashSet;

/**
 * Represents a Candidate user in the Nexcruit system.
 */
public class Candidate extends User {
    private static final long serialVersionUID = 1L;

    private String phone;
    private String education;
    private double cgpa;
    private int experienceYears;
    private ArrayList<String> skills;

    public Candidate(String userId, String name, String email, String password,
                     String phone, String education, double cgpa, int experienceYears) {
        super(userId, name, email, password, "CANDIDATE");
        this.phone = phone;
        this.education = education;
        this.cgpa = cgpa;
        this.experienceYears = experienceYears;
        this.skills = new ArrayList<String>();
    }

    public Candidate(String userId, String name, String email, String password,
                     String phone, String education, double cgpa, int experienceYears,
                     ArrayList<String> skills) {
        super(userId, name, email, password, "CANDIDATE");
        this.phone = phone;
        this.education = education;
        this.cgpa = cgpa;
        this.experienceYears = experienceYears;
        this.skills = normalizeSkills(skills);
    }

    private ArrayList<String> normalizeSkills(ArrayList<String> rawSkills) {
        ArrayList<String> cleanList = new ArrayList<String>();
        if (rawSkills == null) {
            return cleanList;
        }
        HashSet<String> seenLower = new HashSet<String>();
        for (String skill : rawSkills) {
            if (skill != null && !skill.trim().isEmpty()) {
                String trimmed = skill.trim();
                String key = trimmed.toLowerCase();
                if (!seenLower.contains(key)) {
                    seenLower.add(key);
                    cleanList.add(trimmed);
                }
            }
        }
        return cleanList;
    }

    @Override
    public void displayProfile() {
        System.out.println("----------------- CANDIDATE PROFILE -----------------");
        System.out.println("Candidate ID     : " + getUserId());
        System.out.println("Account Status   : " + getStatusLabel());
        System.out.println("Full Name        : " + getName());
        System.out.println("Email Address    : " + getEmail());
        System.out.println("Phone Number     : " + (phone != null && !phone.isEmpty() ? phone : "Not specified"));
        System.out.println("Education/Degree : " + (education != null && !education.isEmpty() ? education : "Not specified"));
        System.out.printf("Cumulative CGPA  : %.2f / 10.0%n", cgpa);
        System.out.println("Experience       : " + experienceYears + " year(s)");
        System.out.print("Technical Skills : ");
        if (skills == null || skills.isEmpty()) {
            System.out.println("No skills added yet");
        } else {
            System.out.println(String.join(", ", skills));
        }
        System.out.println("-----------------------------------------------------");
    }

    public void updateProfile(String name, String phone, String education, double cgpa, int experienceYears) {
        setName(name);
        this.phone = phone;
        this.education = education;
        this.cgpa = cgpa;
        this.experienceYears = experienceYears;
    }

    public void updateProfile(String name, String phone, String education, double cgpa, int experienceYears, ArrayList<String> skills) {
        updateProfile(name, phone, education, cgpa, experienceYears);
        this.skills = normalizeSkills(skills);
    }

    public void addSkill(String skill) {
        if (skill == null || skill.trim().isEmpty()) {
            return;
        }
        String cleanSkill = skill.trim();
        for (String existing : skills) {
            if (existing.equalsIgnoreCase(cleanSkill)) {
                return;
            }
        }
        skills.add(cleanSkill);
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEducation() {
        return education;
    }

    public void setEducation(String education) {
        this.education = education;
    }

    public double getCgpa() {
        return cgpa;
    }

    public void setCgpa(double cgpa) {
        this.cgpa = cgpa;
    }

    public int getExperienceYears() {
        return experienceYears;
    }

    public void setExperienceYears(int experienceYears) {
        this.experienceYears = experienceYears;
    }

    public ArrayList<String> getSkills() {
        return new ArrayList<String>(skills);
    }

    public void setSkills(ArrayList<String> skills) {
        this.skills = normalizeSkills(skills);
    }
}
