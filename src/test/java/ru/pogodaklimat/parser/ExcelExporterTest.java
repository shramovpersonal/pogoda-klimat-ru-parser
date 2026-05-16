package ru.pogodaklimat.parser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.pogodaklimat.parser.model.ChronicleTable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExcelExporterTest {
    @TempDir
    Path tempDir;

    @Test
    void createsXlsxWorkbook() throws Exception {
        ChronicleTable table = new ChronicleTable(
                "Тестовая летопись",
                "Москва",
                "https://example.test",
                List.of("янв", "фев", "за год"),
                List.of(List.of("2026", "-8.2", "-8.6", "999.9"))
        );

        Path file = tempDir.resolve("chronicle.xlsx");
        new ExcelExporter().save(table, file);

        assertTrue(Files.size(file) > 0);
        try (ZipFile zipFile = new ZipFile(file.toFile())) {
            assertNotNull(zipFile.getEntry("[Content_Types].xml"));
            assertNotNull(zipFile.getEntry("xl/workbook.xml"));
            assertNotNull(zipFile.getEntry("xl/worksheets/sheet1.xml"));
            assertNotNull(zipFile.getEntry("xl/styles.xml"));
        }
    }
}
