package sers.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/** The Excel files. Other tests use rows() and cells() to read them back. */
public class ExcelFileTest {

	/** The files inside the Excel file, which all have to be valid XML. */
	private static Map<String, Document> open(ExcelFile file) throws Exception {
		Map<String, Document> parts = new LinkedHashMap<>();
		try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(file.toBytes()))) {
			for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
				parts.put(entry.getName(), DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new ByteArrayInputStream(zip.readAllBytes())));
			}
		}
		return parts;
	}

	private static List<Element> all(Object parent, String tag) {
		var found = parent instanceof Document d ? d.getElementsByTagName(tag) : ((Element) parent).getElementsByTagName(tag);
		List<Element> list = new ArrayList<>();
		for (int i = 0; i < found.getLength(); i++) {
			list.add((Element) found.item(i));
		}
		return list;
	}

	/** Every row as text, such as "1|42-10000|Reyes, Ana". Empty cells are left out. */
	public static List<String> rows(ExcelFile file) throws Exception {
		List<String> rows = new ArrayList<>();
		for (Element row : all(open(file).get("xl/worksheets/sheet1.xml"), "row")) {
			rows.add(String.join("|", all(row, "c").stream().map(Element::getTextContent).toList()));
		}
		return rows;
	}

	/** Where each cell is and what is in it, such as A5 and "Student ID". Numbers start with #. */
	public static Map<String, String> cells(ExcelFile file) throws Exception {
		Map<String, String> cells = new LinkedHashMap<>();
		for (Element cell : all(open(file).get("xl/worksheets/sheet1.xml"), "c")) {
			cells.put(cell.getAttribute("r"), (cell.getAttribute("t").equals("inlineStr") ? "" : "#") + cell.getTextContent());
		}
		return cells;
	}

	@Test
	void hasATitleHeadingsAndRows() throws Exception {
		ExcelFile file = new ExcelFile("Test", "Title").line("One line").column("Name", 20).number("Amount", 10).number("Grade", 10)
				.row("Ana", 1500, new BigDecimal("1.50")).row(null, 0, "INC").row("", 2, null);
		assertEquals(Map.of("A1", "Title", "A2", "One line", "A4", "Name", "B4", "Amount", "C4", "Grade", "A5", "Ana", "B5", "#1500", "C5", "#1.50",
				"B6", "#0", "C6", "INC").entrySet(), withoutLastRow(cells(file)).entrySet());
		assertEquals("#2", cells(file).get("B7"));
		assertFalse(cells(file).containsKey("A7"), "empty text leaves the cell empty");
	}

	private static Map<String, String> withoutLastRow(Map<String, String> cells) {
		cells.keySet().removeIf(cell -> cell.endsWith("7"));
		return cells;
	}

	@Test
	void whatPeopleTypeIsNeverAFormulaAndNeverBreaksTheFile() throws Exception {
		String[] names = { "=1+1", "=HYPERLINK(\"http://example.com\")", "+63", "-1", "@SUM(A1)", "<b>Ana & \"Ben\"</b>", "O'Neil", "Ñoño", "李 \uD83D\uDE00",
				"  spaces  ", "]]>" };
		ExcelFile file = new ExcelFile("Test", "<Title>").column("Name", 20);
		for (String name : names) {
			file.row(name);
		}
		file.row("a\u0000b\u0007c\uD800d\uFFFFe"); // XML has no way to write these
		Map<String, String> cells = cells(file);
		for (int i = 0; i < names.length; i++) {
			assertEquals(names[i], cells.get("A" + (i + 4)));
		}
		assertEquals("abcde", cells.get("A" + (names.length + 4)));
		assertTrue(all(open(file).get("xl/worksheets/sheet1.xml"), "f").isEmpty(), "there are no formulas");
	}

	@Test
	void theTabHasANameExcelAllows() throws Exception {
		for (String name : List.of("Class [list]: a/b\\c?*'s, longer than 31 characters", "Short")) {
			String tab = all(open(new ExcelFile(name, "x").column("a", 1)).get("xl/workbook.xml"), "sheet").get(0).getAttribute("name");
			assertTrue(tab.length() <= 31 && !tab.matches(".*[\\[\\]:*?/\\\\'].*"), tab);
		}
	}

	@Test
	void columnsAfterZHaveTwoLetters() throws Exception {
		ExcelFile file = new ExcelFile("Test", "x");
		Object[] cells = new Object[54];
		for (int i = 0; i < cells.length; i++) {
			file.column("c" + i, 5);
			cells[i] = i;
		}
		Map<String, String> read = cells(file.row(cells));
		assertEquals("#25", read.get("Z4"));
		assertEquals("#26", read.get("AA4"));
		assertEquals("#53", read.get("BB4"));
		assertThrows(IllegalArgumentException.class, () -> file.row("too few"));
	}
}
