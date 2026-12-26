package sers.model;

/** The sign-in details of a new student or teacher. The password is shown once and only its hash is stored. */
public record Login(String username, String password) {
}
