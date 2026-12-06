import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CsvExporterTest {

    private static final String[] HEADER = {"Transaction ID", "Type", "Amount"};

    @Test
    void plainValuesAreNotQuoted() {
        assertEquals("DEPOSIT", CsvExporter.escape("DEPOSIT"));
        assertEquals("250.50", CsvExporter.escape("250.50"));
        assertEquals("", CsvExporter.escape(""));
    }

    @Test
    void nullBecomesAnEmptyField() {
        assertEquals("", CsvExporter.escape(null));
    }

    @Test
    void valuesWithCommasAreQuoted() {
        assertEquals("\"Kumar, Arvind\"", CsvExporter.escape("Kumar, Arvind"));
    }

    @Test
    void quotesInsideAValueAreDoubled() {
        assertEquals("\"say \"\"hi\"\"\"", CsvExporter.escape("say \"hi\""));
    }

    @Test
    void valuesWithLineBreaksAreQuoted() {
        assertEquals("\"line one\nline two\"", CsvExporter.escape("line one\nline two"));
        assertEquals("\"a\rb\"", CsvExporter.escape("a\rb"));
    }

    @Test
    void headerOnlyWhenThereAreNoRows() {
        assertEquals("Transaction ID,Type,Amount\r\n", CsvExporter.toCsv(HEADER, new ArrayList<>()));
    }

    @Test
    void everyRowBecomesOneLineInOrder() {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"1", "INITIAL_DEPOSIT", "1000.00"});
        rows.add(new String[]{"2", "WITHDRAW", "50.25"});

        assertEquals("Transaction ID,Type,Amount\r\n"
                + "1,INITIAL_DEPOSIT,1000.00\r\n"
                + "2,WITHDRAW,50.25\r\n", CsvExporter.toCsv(HEADER, rows));
    }

    @Test
    void writesTheSameTextToAFileAsUtf8(@TempDir Path folder) throws IOException {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"7", "DEPOSIT", "₹10"});
        Path file = folder.resolve("history.csv");

        CsvExporter.write(file, HEADER, rows);

        assertEquals(CsvExporter.toCsv(HEADER, rows),
                new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
    }
}
