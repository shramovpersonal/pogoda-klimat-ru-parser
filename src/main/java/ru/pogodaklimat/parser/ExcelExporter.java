package ru.pogodaklimat.parser;

import ru.pogodaklimat.parser.model.ChronicleTable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class ExcelExporter {
    private static final Pattern NUMBER = Pattern.compile("-?\\d+(\\.\\d+)?");

    public void save(ChronicleTable table, Path path) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(path))) {
            write(zip, "[Content_Types].xml", contentTypes());
            write(zip, "_rels/.rels", packageRelationships());
            write(zip, "xl/workbook.xml", workbook());
            write(zip, "xl/_rels/workbook.xml.rels", workbookRelationships());
            write(zip, "xl/styles.xml", styles());
            write(zip, "xl/worksheets/sheet1.xml", worksheet(table));
        }
    }

    private String worksheet(ChronicleTable table) {
        int headerCount = table.headers().size();
        String lastHeaderCell = columnName(headerCount) + "1";
        StringBuilder xml = new StringBuilder();
        xml.append("""
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                <sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>
                <sheetFormatPr defaultRowHeight="18"/>
                """);
        xml.append("<cols><col min=\"1\" max=\"1\" width=\"10\" customWidth=\"1\"/><col min=\"2\" max=\"")
                .append(Math.max(2, headerCount))
                .append("\" width=\"11\" customWidth=\"1\"/></cols>\n");
        xml.append("""
                <sheetData>
                """);

        appendRow(xml, 1, table.headers(), true);
        int rowIndex = 2;
        for (List<String> row : table.rows()) {
            appendRow(xml, rowIndex++, row, false);
        }

        xml.append("""
                </sheetData>
                """);
        xml.append("<autoFilter ref=\"A1:").append(lastHeaderCell).append("\"/>\n");
        xml.append("""
                </worksheet>
                """);
        return xml.toString();
    }

    private void appendRow(StringBuilder xml, int rowIndex, List<String> values, boolean header) {
        xml.append("<row r=\"").append(rowIndex).append("\">");
        for (int columnIndex = 0; columnIndex < values.size(); columnIndex++) {
            String reference = columnName(columnIndex + 1) + rowIndex;
            xml.append(cell(reference, values.get(columnIndex), header));
        }
        xml.append("</row>\n");
    }

    private String cell(String reference, String value, boolean header) {
        String style = header ? " s=\"1\"" : "";
        if (value == null || value.isBlank()) {
            return "<c r=\"" + reference + "\"" + style + "/>";
        }
        if (!header && NUMBER.matcher(value).matches()) {
            return "<c r=\"" + reference + "\"" + style + "><v>" + value + "</v></c>";
        }
        return "<c r=\"" + reference + "\"" + style + " t=\"inlineStr\"><is><t>" + escapeXml(value) + "</t></is></c>";
    }

    private String columnName(int index) {
        StringBuilder name = new StringBuilder();
        while (index > 0) {
            index--;
            name.insert(0, (char) ('A' + index % 26));
            index /= 26;
        }
        return name.toString();
    }

    private void write(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private String escapeXml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    private String contentTypes() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                <Default Extension="xml" ContentType="application/xml"/>
                <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
                </Types>
                """;
    }

    private String packageRelationships() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                </Relationships>
                """;
    }

    private String workbook() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                <sheets><sheet name="Летопись" sheetId="1" r:id="rId1"/></sheets>
                </workbook>
                """;
    }

    private String workbookRelationships() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
                </Relationships>
                """;
    }

    private String styles() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                <fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts>
                <fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills>
                <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
                <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
                <cellXfs count="2"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/></cellXfs>
                </styleSheet>
                """;
    }
}
