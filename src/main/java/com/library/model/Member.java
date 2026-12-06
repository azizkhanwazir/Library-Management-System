package com.library.model;

public class Member {
    private int id;
    private String name;
    private String email;
    private String phone;
    private String address;
    private boolean active;

    public Member() {}

    public int getId()               { return id; }
    public void setId(int id)        { this.id = id; }
    public String getName()          { return name; }
    public void setName(String n)    { this.name = n; }
    public String getEmail()         { return email; }
    public void setEmail(String e)   { this.email = e; }
    public String getPhone()         { return phone; }
    public void setPhone(String p)   { this.phone = p; }
    public String getAddress()       { return address; }
    public void setAddress(String a) { this.address = a; }
    public boolean isActive()        { return active; }
    public void setActive(boolean a) { this.active = a; }

    @Override public String toString() { return name + " (" + email + ")"; }
}
