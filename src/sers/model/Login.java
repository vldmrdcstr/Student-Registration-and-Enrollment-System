package sers.model;

/** A new student's sign-in details. The password is shown once and only its hash is stored. */
public record Login(String studentID, String password) {
}
