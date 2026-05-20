package com.library.models;

public class Student {
    private int id;
    private String name;
    private String studentId;
    private String email;
    private String phone;
    private String department;
    private boolean active;

    public Student(String name, String studentId, String email) {
        this(name, studentId, email, "", "General");
    }

    public Student(String name, String studentId, String email, String phone, String department) {
        this.name = name;
        this.studentId = studentId;
        this.email = email;
        this.phone = phone;
        this.department = department;
        this.active = true;
    }

    public Student(int id, String name, String studentId, String email) {
        this(id, name, studentId, email, "", "General", true);
    }

    public Student(int id, String name, String studentId, String email, String phone, String department, boolean active) {
        this.id = id;
        this.name = name;
        this.studentId = studentId;
        this.email = email;
        this.phone = phone;
        this.department = department;
        this.active = active;
    }

    public int getId()          { return id; }
    public String getName()     { return name; }
    public String getStudentId(){ return studentId; }
    public String getEmail()    { return email; }
    public String getPhone()    { return phone; }
    public String getDepartment(){ return department; }
    public boolean isActive()   { return active; }

    public void setId(int id)   { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setStudentId(String studentId) { this.studentId = studentId; }
    public void setEmail(String email) { this.email = email; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setDepartment(String department) { this.department = department; }
    public void setActive(boolean active) { this.active = active; }

    @Override
    public String toString() {
        return String.format("  [ID:%-3d] %-20s | Student ID: %-12s | Dept: %-12s | %s",
                id, name, studentId, department, active ? "Active" : "Inactive");
    }
}
