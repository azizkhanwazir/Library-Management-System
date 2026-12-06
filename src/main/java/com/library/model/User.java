package com.library.model;

public class User {
    private int id;
    private String username;
    private String role;
    private String fullName;

    public User() {}
    public User(int id, String username, String role, String fullName) {
        this.id = id; this.username = username;
        this.role = role; this.fullName = fullName;
    }

    public int getId()           { return id; }
    public void setId(int id)    { this.id = id; }
    public String getUsername()  { return username; }
    public void setUsername(String u) { this.username = u; }
    public String getRole()      { return role; }
    public void setRole(String r){ this.role = r; }
    public String getFullName()  { return fullName; }
    public void setFullName(String n) { this.fullName = n; }
    public boolean isAdmin()     { return "ADMIN".equalsIgnoreCase(role); }
}
