package sers.model;

/** A teacher's account. "newPassword" means they still have to replace the password the administrator gave them. */
public record Teacher(int id, String username, String name, boolean newPassword, boolean active, int courses) {

	/** "Open", "Closed" or "Not used yet" */
	public String account() {
		return !active ? "Closed" : newPassword ? "Not used yet" : "Open";
	}
}
