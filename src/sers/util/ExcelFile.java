package sers.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * An Excel file (.xlsx) with one table in it. Such a file is a zip file with a few small XML files inside, so this needs
 * no library. Text is always saved as text, never as a formula, whatever a student typed.
 */
public final class ExcelFile {

	private record Column(String name, int width, boolean right) {
	}

	// The places of the styles in STYLES, below
	private static final int TEXT = 0, TITLE = 1, HEAD = 2, HEAD_RIGHT = 3, WHOLE = 4, DECIMAL = 5, TEXT_RIGHT = 6;
	private static final int PAGE = 100; // wider tables are printed sideways

	private final String name, title;
	private final List<String> lines = new ArrayList<>();
	private final List<Column> columns = new ArrayList<>();
	private final List<Object[]> rows = new ArrayList<>();

	/** The name is on the tab at the bottom, and the title in the first row. */
	public ExcelFile(String name, String title) {
		this.name = name.replaceAll("[\\[\\]:*?/\\\\']", " ").substring(0, Math.min(31, name.length())); // what Excel allows
		this.title = title;
	}

	/** Something to know about the table, in a row between the title and the table. */
	public ExcelFile line(String text) {
		lines.add(text);
		return this;
	}

	/** The width is about how many characters fit. */
	public ExcelFile column(String heading, int width) {
		columns.add(new Column(heading, width, false));
		return this;
	}

	/** A column whose text is at the right end, for numbers. */
	public ExcelFile number(String heading, int width) {
		columns.add(new Column(heading, width, true));
		return this;
	}

	/** One value for each column: an Integer, a BigDecimal, or text. Null leaves a cell empty. */
	public ExcelFile row(Object... cells) {
		if (cells.length != columns.size()) {
			throw new IllegalArgumentException(cells.length + " cells for " + columns.size() + " columns");
		}
		rows.add(cells);
		return this;
	}

	public byte[] toBytes() {
		int head = lines.size() + 3; // the title, the lines, an empty row, then the headings
		Map<String, String> files = new LinkedHashMap<>();
		files.put("[Content_Types].xml", TYPES);
		files.put("_rels/.rels", START);
		files.put("xl/workbook.xml", workbook(head));
		files.put("xl/_rels/workbook.xml.rels", PARTS);
		files.put("xl/styles.xml", STYLES);
		files.put("xl/worksheets/sheet1.xml", sheet(head));
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
			for (Map.Entry<String, String> file : files.entrySet()) {
				zip.putNextEntry(new ZipEntry(file.getKey()));
				zip.write((XML + file.getValue()).getBytes(StandardCharsets.UTF_8));
				zip.closeEntry();
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e); // cannot happen: nothing is written to the disk here
		}
		return bytes.toByteArray();
	}

	private String workbook(int head) {
		return "<workbook xmlns=\"" + MAIN + "\" xmlns:r=\"" + LINKS + "\"><sheets><sheet name=\"" + clean(name)
				+ "\" sheetId=\"1\" r:id=\"rId1\"/></sheets>" // the headings are printed on every page
				+ "<definedNames><definedName name=\"_xlnm.Print_Titles\" localSheetId=\"0\">'" + clean(name) + "'!$" + head + ":$" + head
				+ "</definedName></definedNames></workbook>";
	}

	private String sheet(int head) {
		int last = head + rows.size();
		String table = "A" + head + ":" + letter(columns.size() - 1) + last;
		StringBuilder xml = new StringBuilder("<worksheet xmlns=\"" + MAIN + "\"><sheetPr><pageSetUpPr fitToPage=\"1\"/></sheetPr>");
		// The headings stay in place while the rows below them scroll
		xml.append("<sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"" + head + "\" topLeftCell=\"A" + (head + 1)
				+ "\" activePane=\"bottomLeft\" state=\"frozen\"/><selection pane=\"bottomLeft\" activeCell=\"A" + (head + 1) + "\" sqref=\"A"
				+ (head + 1) + "\"/></sheetView></sheetViews><cols>");
		for (int i = 0; i < columns.size(); i++) {
			xml.append("<col min=\"" + (i + 1) + "\" max=\"" + (i + 1) + "\" width=\"" + (columns.get(i).width() + 2) + "\" customWidth=\"1\"/>");
		}
		xml.append("</cols><sheetData><row r=\"1\" ht=\"24\" customHeight=\"1\">");
		cell(xml, 0, 1, TITLE, title);
		xml.append("</row>");
		for (int i = 0; i < lines.size(); i++) {
			xml.append("<row r=\"" + (i + 2) + "\">");
			cell(xml, 0, i + 2, TEXT, lines.get(i));
			xml.append("</row>");
		}
		xml.append("<row r=\"" + head + "\" ht=\"20\" customHeight=\"1\">");
		for (int i = 0; i < columns.size(); i++) {
			cell(xml, i, head, columns.get(i).right() ? HEAD_RIGHT : HEAD, columns.get(i).name());
		}
		xml.append("</row>");
		for (int r = 0; r < rows.size(); r++) {
			int number = head + 1 + r;
			xml.append("<row r=\"" + number + "\">");
			for (int i = 0; i < columns.size(); i++) {
				Object value = rows.get(r)[i];
				cell(xml, i, number, value instanceof Integer ? WHOLE : value instanceof BigDecimal ? DECIMAL
						: columns.get(i).right() ? TEXT_RIGHT : TEXT, value);
			}
			xml.append("</row>");
		}
		boolean wide = columns.stream().mapToInt(Column::width).sum() > PAGE;
		return xml.append("</sheetData><autoFilter ref=\"" + table + "\"/>"
				+ "<pageMargins left=\"0.4\" right=\"0.4\" top=\"0.5\" bottom=\"0.6\" header=\"0.3\" footer=\"0.3\"/>"
				+ "<pageSetup paperSize=\"9\" orientation=\"" + (wide ? "landscape" : "portrait") + "\" fitToHeight=\"0\"/>"
				+ "<headerFooter><oddFooter>&amp;CPage &amp;P of &amp;N</oddFooter></headerFooter>"
				// Phone numbers are text on purpose, so Excel should not mark them
				+ "<ignoredErrors><ignoredError sqref=\"" + table + "\" numberStoredAsText=\"1\"/></ignoredErrors></worksheet>").toString();
	}

	private static void cell(StringBuilder xml, int column, int row, int style, Object value) {
		if (value == null || value.toString().isEmpty()) {
			return;
		}
		String start = "<c r=\"" + letter(column) + row + "\" s=\"" + style + "\"";
		if (value instanceof Number) {
			xml.append(start + "><v>" + value + "</v></c>");
		} else {
			xml.append(start + " t=\"inlineStr\"><is><t xml:space=\"preserve\">" + clean(value.toString()) + "</t></is></c>");
		}
	}

	/** 0 is A, 25 is Z, 26 is AA. */
	private static String letter(int column) {
		return (column < 26 ? "" : letter(column / 26 - 1)) + (char) ('A' + column % 26);
	}

	/** Text that is safe inside XML. Characters that XML does not know are left out, or Excel could not open the file. */
	private static String clean(String text) {
		StringBuilder safe = new StringBuilder();
		text.codePoints().forEach(c -> {
			switch (c) {
			case '&' -> safe.append("&amp;");
			case '<' -> safe.append("&lt;");
			case '>' -> safe.append("&gt;");
			case '"' -> safe.append("&quot;");
			default -> {
				if (c == '\t' || c == '\n' || c >= ' ' && c < 0xD800 || c >= 0xE000 && c < 0xFFFE || c >= 0x10000) {
					safe.appendCodePoint(c);
				}
			}
			}
		});
		return safe.toString();
	}

	// ---- The parts that are the same in every file ----

	private static final String XML = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n";
	private static final String MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
	private static final String LINKS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
	private static final String TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.";

	private static final String TYPES = "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
			+ "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
			+ "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
			+ "<Override PartName=\"/xl/workbook.xml\" ContentType=\"" + TYPE + "sheet.main+xml\"/>"
			+ "<Override PartName=\"/xl/styles.xml\" ContentType=\"" + TYPE + "styles+xml\"/>"
			+ "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"" + TYPE + "worksheet+xml\"/></Types>";

	private static final String RELATIONS = "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">";
	private static final String START = RELATIONS + "<Relationship Id=\"rId1\" Type=\"" + LINKS
			+ "/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>";
	private static final String PARTS = RELATIONS + "<Relationship Id=\"rId1\" Type=\"" + LINKS
			+ "/worksheet\" Target=\"worksheets/sheet1.xml\"/><Relationship Id=\"rId2\" Type=\"" + LINKS
			+ "/styles\" Target=\"styles.xml\"/></Relationships>";

	/** Fonts: normal, title, heading. Fills: Excel wants the first two, the third is brown. The last list has the styles. */
	private static final String STYLES = "<styleSheet xmlns=\"" + MAIN + "\"><fonts count=\"3\">"
			+ "<font><sz val=\"11\"/><name val=\"Calibri\"/></font>"
			+ "<font><b/><sz val=\"16\"/><color rgb=\"FF5A2D00\"/><name val=\"Calibri\"/></font>"
			+ "<font><b/><sz val=\"11\"/><color rgb=\"FFFFFFFF\"/><name val=\"Calibri\"/></font></fonts>"
			+ "<fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill>"
			+ "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF5A2D00\"/><bgColor indexed=\"64\"/></patternFill></fill></fills>"
			+ "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>"
			+ "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs><cellXfs count=\"7\">"
			+ style(0, 0, 0, "left") + style(0, 1, 0, "left") + style(0, 2, 2, "left") + style(0, 2, 2, "right")
			+ style(3, 0, 0, "right") + style(2, 0, 0, "right") + style(0, 0, 0, "right") // 3 is 1,500 and 2 is 1.50
			+ "</cellXfs><cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles></styleSheet>";

	private static String style(int format, int font, int fill, String side) {
		return "<xf numFmtId=\"" + format + "\" fontId=\"" + font + "\" fillId=\"" + fill + "\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\" "
				+ "applyFont=\"1\" applyFill=\"1\" applyAlignment=\"1\"><alignment horizontal=\"" + side + "\" vertical=\"center\""
				+ (side.equals("right") ? " indent=\"1\"" : "") + "/></xf>"; // or numbers would touch the text in the next column
	}
}
