package ru.pogodaklimat.parser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.pogodaklimat.parser.model.ChronicleTable;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalculatedExcelExporterTest {
    @TempDir
    Path tempDir;

    @Test
    void createsWorkbookWithCalculationSheetFormulasAndCharts() throws Exception {
        ChronicleTable table = new ChronicleTable(
                "Средние месячные и годовые температуры воздуха в Москве",
                "Москва",
                "https://www.pogodaiklimat.ru/history/27612.htm",
                List.of("янв", "фев", "мар", "апр", "май", "июн", "июл", "авг", "сен", "окт", "ноя", "дек", "за год"),
                List.of(
                        List.of("2024", "-8.2", "-8.6", "4.9", "5.7", "999.9", "999.9", "999.9", "999.9", "999.9", "999.9", "999.9", "999.9", "999.9"),
                        List.of("2025", "-5.4", "-0.9", "-0.7", "5.8", "10.7", "18.9", "20.7", "21.9", "10.1", "7.2", "-0.6", "-4.1", "7.0")
                )
        );

        Path file = tempDir.resolve("расчет_moscow.xlsx");
        new CalculatedExcelExporter().save(table, file);

        assertTrue(Files.size(file) > 0);
        try (ZipFile zipFile = new ZipFile(file.toFile())) {
            assertNotNull(zipFile.getEntry("xl/worksheets/sheet1.xml"));
            assertNotNull(zipFile.getEntry("xl/worksheets/sheet2.xml"));
            assertNotNull(zipFile.getEntry("xl/charts/chart1.xml"));
            assertNotNull(zipFile.getEntry("xl/charts/chart2.xml"));
            assertNotNull(zipFile.getEntry("xl/charts/chart3.xml"));

            String workbook = new String(zipFile.getInputStream(zipFile.getEntry("xl/workbook.xml")).readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(workbook.contains("Расчет средних значений"));

            String calculationSheet = new String(zipFile.getInputStream(zipFile.getEntry("xl/worksheets/sheet2.xml")).readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(calculationSheet.contains("Средние значения по годам и сезонам"));
            assertTrue(calculationSheet.contains("SUMPRODUCT((&apos;Летопись&apos;!B2:M2&lt;999.9)*&apos;Летопись&apos;!B2:M2)"));
            assertTrue(calculationSheet.contains("ISNUMBER(B3:B4"));
            assertFalse(calculationSheet.contains("AVERAGEIF"));
        }
    }
}
