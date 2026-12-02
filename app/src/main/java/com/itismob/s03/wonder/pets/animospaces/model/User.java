package com.itismob.s03.wonder.pets.animospaces.model;

public class User {
    private String email;
    private String idNumber;
    private String firstName;
    private String lastName;
    private String password;
    private String role;
    private String profileImageUri;

    public User() {
        // Required for Firestore
    }

    public User(String email, String idNumber, String firstName, String lastName, String password, String role) {
        this(email, idNumber, firstName, lastName, password, role, "");
    }

    public User(String email, String idNumber, String firstName, String lastName, String password, String role, String profileImageUri) {
        this.email = email;
        this.idNumber = idNumber;
        this.firstName = firstName;
        this.lastName = lastName;
        this.password = password;
        this.role = role;
        this.profileImageUri = profileImageUri;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getIdNumber() {
        return idNumber;
    }

    public void setIdNumber(String idNumber) {
        this.idNumber = idNumber;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getProfileImageUri() {
        return profileImageUri;
    }

    public void setProfileImageUri(String profileImageUri) {
        this.profileImageUri = profileImageUri;
    }
}
