package com.library.services;

import com.library.models.Student;
import com.library.storage.DatabaseManager;

import java.util.List;

public class StudentService {

    private final DatabaseManager db;

    public StudentService(DatabaseManager db) {
        this.db = db;
    }

    public boolean registerStudent(String name, String studentId, String email, String phone, String department) {
        if (name.isBlank() || studentId.isBlank()) {
            System.out.println("  Name and Student ID cannot be empty.");
            return false;
        }
        Student student = new Student(clean(name), clean(studentId).toUpperCase(), clean(email), clean(phone),
                defaultText(department, "General"));
        boolean success = db.insertStudent(student);
        if (success) System.out.println("  Student registered successfully! [ID: " + student.getId() + "]");
        return success;
    }

    public boolean updateStudent(int id, String name, String studentId, String email, String phone,
                                 String department, boolean active) {
        Student student = db.getStudentById(id);
        if (student == null) {
            System.out.println("  Student not found.");
            return false;
        }
        student.setName(clean(name));
        student.setStudentId(clean(studentId).toUpperCase());
        student.setEmail(clean(email));
        student.setPhone(clean(phone));
        student.setDepartment(defaultText(department, "General"));
        student.setActive(active);
        boolean success = db.updateStudent(student);
        if (success) System.out.println("  Student updated successfully.");
        return success;
    }

    public boolean deleteStudent(int id) {
        Student student = db.getStudentById(id);
        if (student == null) {
            System.out.println("  Student not found.");
            return false;
        }
        if (db.countActiveIssuesForStudent(id) > 0) {
            System.out.println("  Cannot delete a student with active issued books.");
            return false;
        }
        boolean success = db.deleteStudent(id);
        if (success) System.out.println("  Student deleted successfully.");
        return success;
    }

    public void listAllStudents() {
        printStudents(db.getAllStudents(), "No students registered.");
    }

    public void searchStudents(String keyword) {
        List<Student> results = db.searchStudents(keyword);
        if (results.isEmpty()) {
            System.out.println("  No students found matching: \"" + keyword + "\"");
            return;
        }
        printStudents(results, "No students found.");
    }

    public Student getStudentById(int id) {
        return db.getStudentById(id);
    }

    public void printStudentDetails(int id) {
        Student s = db.getStudentById(id);
        if (s == null) {
            System.out.println("  Student not found.");
            return;
        }
        System.out.println("  ID             : " + s.getId());
        System.out.println("  Name           : " + s.getName());
        System.out.println("  Student ID     : " + s.getStudentId());
        System.out.println("  Email          : " + s.getEmail());
        System.out.println("  Phone          : " + s.getPhone());
        System.out.println("  Department     : " + s.getDepartment());
        System.out.println("  Status         : " + (s.isActive() ? "Active" : "Inactive"));
    }

    private void printStudents(List<Student> students, String emptyMessage) {
        if (students.isEmpty()) {
            System.out.println("  " + emptyMessage);
            return;
        }
        printDivider();
        System.out.printf("  %-5s %-22s %-14s %-18s %-14s %s%n",
                "ID", "Name", "Student ID", "Department", "Phone", "Status");
        printDivider();
        students.forEach(s ->
                System.out.printf("  %-5d %-22s %-14s %-18s %-14s %s%n",
                        s.getId(), truncate(s.getName(), 20), s.getStudentId(),
                        truncate(s.getDepartment(), 16), truncate(s.getPhone(), 12),
                        s.isActive() ? "Active" : "Inactive")
        );
        printDivider();
        System.out.println("  Total students: " + students.size());
    }

    private void printDivider() {
        System.out.println("  " + "-".repeat(90));
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max - 1) + "." : s;
    }

    private String clean(String s) {
        return s == null ? "" : s.trim();
    }

    private String defaultText(String value, String fallback) {
        String cleaned = clean(value);
        return cleaned.isBlank() ? fallback : cleaned;
    }
}
