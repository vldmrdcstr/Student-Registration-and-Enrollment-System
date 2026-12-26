package sers.ui.parts;

import java.awt.Desktop;
import java.awt.FileDialog;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import javax.swing.filechooser.FileSystemView;

import sers.ui.look.Popup;
import sers.util.ExcelFile;

/** Saves an Excel file where the user wants it, and offers to open it. */
public final class SaveFile {

	private static final String END = ".xlsx";
	private static String folder = FileSystemView.getFileSystemView().getDefaultDirectory().getPath(); // Documents, at first

	private SaveFile() {
	}

	/** Asks for the folder and the name with the normal Windows dialog, which also asks before it replaces a file. */
	public static void excel(MenuWindow window, String name, ExcelFile file) {
		FileDialog dialog = new FileDialog(window, "Save as Excel", FileDialog.SAVE);
		dialog.setDirectory(folder);
		dialog.setFile(name.replaceAll("[\\\\/:*?\"<>|]", " ") + END); // these cannot be in a file name
		dialog.setVisible(true); // waits here until the dialog is closed
		if (dialog.getFile() == null) {
			return;
		}
		folder = dialog.getDirectory();
		Path path = Path.of(folder, dialog.getFile());
		if (!dialog.getFile().toLowerCase(Locale.ENGLISH).endsWith(END)) {
			path = Path.of(folder, dialog.getFile() + END);
			if (Files.exists(path) && !Popup.confirm(window, "Replace the file?", path.getFileName() + " is already there.", "Replace")) {
				return;
			}
		}
		save(window, path, file);
	}

	private static void save(MenuWindow window, Path path, ExcelFile file) {
		try {
			Files.write(path, file.toBytes());
			window.say(path.getFileName() + " is saved.", "Open", () -> open(window, path));
		} catch (IOException e) {
			e.printStackTrace();
			Popup.tell(window, "The file was not saved", "If " + path.getFileName()
					+ " is open in Excel, close it there and try again. Otherwise, choose another folder.");
		}
	}

	private static void open(MenuWindow window, Path path) {
		try {
			Desktop.getDesktop().open(path.toFile());
		} catch (IOException | IllegalArgumentException | UnsupportedOperationException e) {
			Popup.tell(window, "The file could not be opened", "It is in " + path.getParent()
					+ ". You need Excel or another program for spreadsheets to open it.");
		}
	}
}
