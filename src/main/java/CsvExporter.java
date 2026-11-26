import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

// Writes rows as a CSV file that spreadsheet programs can open
final class CsvExporter {

    private CsvExporter() {
    }

    /**
     * Quotes a value when it contains a comma, a quote or a line break
     * (RFC 4180). Quotes inside the value are doubled.
     */
    static String escape(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    /** Builds the CSV text: one header line followed by one line per row. */
    static String toCsv(String[] header, List<String[]> rows) {
        StringBuilder csv = new StringBuilder();
        appendLine(csv, header);
        for (String[] row : rows) {
            appendLine(csv, row);
        }
        return csv.toString();
    }

    private static void appendLine(StringBuilder csv, String[] values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                csv.append(',');
            }
            csv.append(escape(values[i]));
        }
        csv.append("\r\n");
    }

    static void write(Path file, String[] header, List<String[]> rows) throws IOException {
        Files.write(file, toCsv(header, rows).getBytes(StandardCharsets.UTF_8));
    }
}
