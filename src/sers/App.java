package sers;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import sers.ui.LoginPage;
import sers.util.AppConfig;

/** Start here: opens the login page. */
public class App {

	private static final long BIG = 1_000_000;

	public static void main(String[] args) {
		if (System.getProperty("jpackage.app-path") != null) { // set by the double-click app, see build-app.bat
			keepErrors(AppConfig.file().resolveSibling("errors.log"));
		}
		LoginPage.main(args);
	}

	/** Eclipse shows errors in its console. The double-click app has none, so they go to a file next to its settings. */
	private static void keepErrors(Path log) {
		try {
			boolean add = Files.exists(log) && Files.size(log) < BIG; // otherwise it starts again
			PrintStream file = new PrintStream(new FileOutputStream(log.toFile(), add), true, StandardCharsets.UTF_8);
			file.println("---- Started " + LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS) + " ----");
			System.setErr(file);
			System.setOut(file);
		} catch (IOException e) {
			System.err.println("Cannot write " + log + ": " + e.getMessage()); // the app works without it
		}
	}
}
