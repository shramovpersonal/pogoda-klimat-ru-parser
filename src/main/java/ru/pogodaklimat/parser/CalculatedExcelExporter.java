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

public class CalculatedExcelExporter {
    private static final String DATA_SHEET = "Летопись";
    private static final String CALC_SHEET = "Расчет средних значений";
    private static final String MISSED_VALUE = "999.9";
    private static final Pattern NUMBER = Pattern.compile("-?\\d+(\\.\\d+)?");

    public void save(ChronicleTable table, Path path) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(path))) {
            write(zip, "[Content_Types].xml", contentTypes());
            write(zip, "_rels/.rels", packageRelationships());
            write(zip, "xl/workbook.xml", workbook());
            write(zip, "xl/_rels/workbook.xml.rels", workbookRelationships());
            write(zip, "xl/styles.xml", styles());
            write(zip, "xl/worksheets/sheet1.xml", dataWorksheet(table));
            write(zip, "xl/worksheets/sheet2.xml", calculationWorksheet(table));
            write(zip, "xl/worksheets/_rels/sheet2.xml.rels", calculationSheetRelationships());
            write(zip, "xl/drawings/drawing1.xml", drawing(table.rows().size()));
            write(zip, "xl/drawings/_rels/drawing1.xml.rels", drawingRelationships());
            write(zip, "xl/charts/chart1.xml", annualChart(table.rows().size()));
            write(zip, "xl/charts/chart2.xml", seasonsChart(table.rows().size()));
            write(zip, "xl/charts/chart3.xml", summaryChart(table.rows().size()));
        }
    }

    private String dataWorksheet(ChronicleTable table) {
        StringBuilder xml = worksheetHeader();
        xml.append("<sheetViews><sheetView workbookViewId=\"0\"><pane xSplit=\"1\" ySplit=\"1\" topLeftCell=\"B2\" activePane=\"bottomRight\" state=\"frozen\"/></sheetView></sheetViews>\n");
        xml.append("<sheetFormatPr defaultRowHeight=\"18\"/>\n");
        xml.append("<cols><col min=\"1\" max=\"1\" width=\"10\" customWidth=\"1\"/><col min=\"2\" max=\"14\" width=\"11\" customWidth=\"1\"/></cols>\n");
        xml.append("<sheetData>\n");

        appendRow(xml, 1, table.headers(), true);
        int rowIndex = 2;
        for (List<String> row : table.rows()) {
            appendRow(xml, rowIndex++, row, false);
        }

        xml.append("</sheetData>\n");
        if (!table.rows().isEmpty()) {
            xml.append("<autoFilter ref=\"A1:N").append(table.rows().size() + 1).append("\"/>\n");
        }
        xml.append("</worksheet>\n");
        return xml.toString();
    }

    private String calculationWorksheet(ChronicleTable table) {
        StringBuilder xml = worksheetHeader();
        xml.append("<sheetViews><sheetView workbookViewId=\"0\"><pane xSplit=\"1\" ySplit=\"2\" topLeftCell=\"B3\" activePane=\"bottomRight\" state=\"frozen\"/></sheetView></sheetViews>\n");
        xml.append("<sheetFormatPr defaultRowHeight=\"18\"/>\n");
        xml.append("<cols><col min=\"1\" max=\"1\" width=\"12\" customWidth=\"1\"/><col min=\"2\" max=\"6\" width=\"18\" customWidth=\"1\"/><col min=\"8\" max=\"18\" width=\"14\" customWidth=\"1\"/></cols>\n");
        xml.append("<sheetData>\n");

        appendInlineRow(xml, 1, List.of("Средние значения по годам и сезонам"), true);
        appendInlineRow(xml, 2, List.of("Год", "Среднее за год", "Зима", "Весна", "Лето", "Осень"), true);

        for (int sourceIndex = 0; sourceIndex < table.rows().size(); sourceIndex++) {
            int excelRow = sourceIndex + 3;
            int dataRow = sourceIndex + 2;
            xml.append("<row r=\"").append(excelRow).append("\">");
            appendCell(xml, "A" + excelRow, table.rows().get(sourceIndex).get(0), false);
            appendFormulaCell(xml, "B" + excelRow, averageRange(DATA_SHEET, "B", "M", dataRow));
            appendFormulaCell(xml, "C" + excelRow, winterAverage(sourceIndex, dataRow));
            appendFormulaCell(xml, "D" + excelRow, averageRange(DATA_SHEET, "D", "F", dataRow));
            appendFormulaCell(xml, "E" + excelRow, averageRange(DATA_SHEET, "G", "I", dataRow));
            appendFormulaCell(xml, "F" + excelRow, averageRange(DATA_SHEET, "J", "L", dataRow));
            xml.append("</row>\n");
        }

        int summaryTitleRow = table.rows().size() + 5;
        appendInlineRow(xml, summaryTitleRow, List.of("Средние по всему периоду"), true);
        appendInlineRow(xml, summaryTitleRow + 1, List.of("Показатель", "Среднее значение"), true);

        List<String> names = List.of("Год", "Зима", "Весна", "Лето", "Осень");
        List<String> columns = List.of("B", "C", "D", "E", "F");
        for (int index = 0; index < names.size(); index++) {
            int row = summaryTitleRow + 2 + index;
            xml.append("<row r=\"").append(row).append("\">");
            appendCell(xml, "A" + row, names.get(index), false);
            appendFormulaCell(xml, "B" + row, averageCalculatedRange(columns.get(index), 3, table.rows().size() + 2));
            xml.append("</row>\n");
        }

        xml.append("</sheetData>\n");
        xml.append("<drawing r:id=\"rId1\"/>\n");
        xml.append("</worksheet>\n");
        return xml.toString();
    }

    private void appendRow(StringBuilder xml, int rowIndex, List<String> values, boolean header) {
        xml.append("<row r=\"").append(rowIndex).append("\">");
        for (int index = 0; index < values.size(); index++) {
            appendCell(xml, columnName(index + 1) + rowIndex, values.get(index), header);
        }
        xml.append("</row>\n");
    }

    private void appendInlineRow(StringBuilder xml, int rowIndex, List<String> values, boolean header) {
        appendRow(xml, rowIndex, values, header);
    }

    private void appendCell(StringBuilder xml, String reference, String value, boolean header) {
        String style = header ? " s=\"1\"" : "";
        if (value == null || value.isBlank()) {
            xml.append("<c r=\"").append(reference).append("\"").append(style).append("/>");
        } else if (!header && NUMBER.matcher(value).matches()) {
            xml.append("<c r=\"").append(reference).append("\"").append(style).append("><v>").append(value).append("</v></c>");
        } else {
            xml.append("<c r=\"").append(reference).append("\"").append(style)
                    .append(" t=\"inlineStr\"><is><t>").append(escapeXml(value)).append("</t></is></c>");
        }
    }

    private void appendFormulaCell(StringBuilder xml, String reference, String formula) {
        xml.append("<c r=\"").append(reference).append("\" s=\"2\"><f>")
                .append(escapeXml(formula))
                .append("</f></c>");
    }

    private String averageRange(String sheetName, String firstColumn, String lastColumn, int row) {
        String range = "'" + sheetName + "'!" + firstColumn + row + ":" + lastColumn + row;
        return "IFERROR(SUMPRODUCT((" + range + "<" + MISSED_VALUE + ")*" + range + ")/SUMPRODUCT(--(" + range + "<" + MISSED_VALUE + ")),\"\")";
    }

    private String winterAverage(int sourceIndex, int dataRow) {
        if (sourceIndex == 0) {
            return averageRange(DATA_SHEET, "B", "C", dataRow);
        }

        int previousDataRow = dataRow - 1;
        String previousDecember = "'" + DATA_SHEET + "'!M" + previousDataRow;
        String currentWinter = "'" + DATA_SHEET + "'!B" + dataRow + ":C" + dataRow;
        return "IFERROR((SUMPRODUCT((" + previousDecember + "<" + MISSED_VALUE + ")*" + previousDecember + ")"
                + "+SUMPRODUCT((" + currentWinter + "<" + MISSED_VALUE + ")*" + currentWinter + "))"
                + "/(SUMPRODUCT(--(" + previousDecember + "<" + MISSED_VALUE + "))"
                + "+SUMPRODUCT(--(" + currentWinter + "<" + MISSED_VALUE + "))),\"\")";
    }

    private String averageCalculatedRange(String column, int firstRow, int lastRow) {
        String range = column + firstRow + ":" + column + lastRow;
        return "IFERROR(SUMPRODUCT((ISNUMBER(" + range + "))*(" + range + "<" + MISSED_VALUE + ")*" + range + ")"
                + "/SUMPRODUCT((ISNUMBER(" + range + "))*(" + range + "<" + MISSED_VALUE + ")),\"\")";
    }

    private String drawing(int rowCount) {
        int summaryFirstRow = rowCount + 7;
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <xdr:wsDr xmlns:xdr="http://schemas.openxmlformats.org/drawingml/2006/spreadsheetDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                """ +
                chartAnchor(7, 1, 18, 18, 1, "rId1") +
                chartAnchor(7, 20, 18, 39, 2, "rId2") +
                chartAnchor(0, summaryFirstRow + 3, 6, summaryFirstRow + 19, 3, "rId3") +
                "</xdr:wsDr>\n";
    }

    private String chartAnchor(int col1, int row1, int col2, int row2, int chartNumber, String relationshipId) {
        return """
                <xdr:twoCellAnchor>
                <xdr:from><xdr:col>%d</xdr:col><xdr:colOff>0</xdr:colOff><xdr:row>%d</xdr:row><xdr:rowOff>0</xdr:rowOff></xdr:from>
                <xdr:to><xdr:col>%d</xdr:col><xdr:colOff>0</xdr:colOff><xdr:row>%d</xdr:row><xdr:rowOff>0</xdr:rowOff></xdr:to>
                <xdr:graphicFrame macro="">
                <xdr:nvGraphicFramePr><xdr:cNvPr id="%d" name="Chart %d"/><xdr:cNvGraphicFramePr/></xdr:nvGraphicFramePr>
                <xdr:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/></xdr:xfrm>
                <a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/chart"><c:chart xmlns:c="http://schemas.openxmlformats.org/drawingml/2006/chart" r:id="%s"/></a:graphicData></a:graphic>
                </xdr:graphicFrame>
                <xdr:clientData/>
                </xdr:twoCellAnchor>
                """.formatted(col1, row1, col2, row2, chartNumber + 1, chartNumber, relationshipId);
    }

    private String annualChart(int rowCount) {
        return lineChart(
                "Средняя температура по годам",
                List.of(new Series("Среднее за год", "$B$3:$B$" + (rowCount + 2))),
                "$A$3:$A$" + (rowCount + 2)
        );
    }

    private String seasonsChart(int rowCount) {
        return lineChart(
                "Средняя температура по сезонам",
                List.of(
                        new Series("Зима", "$C$3:$C$" + (rowCount + 2)),
                        new Series("Весна", "$D$3:$D$" + (rowCount + 2)),
                        new Series("Лето", "$E$3:$E$" + (rowCount + 2)),
                        new Series("Осень", "$F$3:$F$" + (rowCount + 2))
                ),
                "$A$3:$A$" + (rowCount + 2)
        );
    }

    private String summaryChart(int rowCount) {
        int firstRow = rowCount + 7;
        int lastRow = firstRow + 4;
        return chartSpaceHeader("Средние значения за весь период") + """
                <c:barChart><c:barDir val="col"/><c:grouping val="clustered"/>
                <c:ser><c:idx val="0"/><c:order val="0"/><c:tx><c:v>Среднее</c:v></c:tx>
                <c:cat><c:strRef><c:f>'%s'!$A$%d:$A$%d</c:f></c:strRef></c:cat>
                <c:val><c:numRef><c:f>'%s'!$B$%d:$B$%d</c:f></c:numRef></c:val>
                </c:ser><c:axId val="10"/><c:axId val="20"/></c:barChart>
                """.formatted(CALC_SHEET, firstRow, lastRow, CALC_SHEET, firstRow, lastRow)
                + chartAxes() + chartSpaceFooter();
    }

    private String lineChart(String title, List<Series> series, String categoryRange) {
        StringBuilder xml = new StringBuilder(chartSpaceHeader(title));
        xml.append("<c:lineChart><c:grouping val=\"standard\"/>\n");
        for (int index = 0; index < series.size(); index++) {
            Series item = series.get(index);
            xml.append("<c:ser><c:idx val=\"").append(index).append("\"/><c:order val=\"").append(index).append("\"/>")
                    .append("<c:tx><c:v>").append(escapeXml(item.name())).append("</c:v></c:tx>")
                    .append("<c:marker><c:symbol val=\"circle\"/></c:marker>")
                    .append("<c:cat><c:numRef><c:f>'").append(CALC_SHEET).append("'!").append(categoryRange).append("</c:f></c:numRef></c:cat>")
                    .append("<c:val><c:numRef><c:f>'").append(CALC_SHEET).append("'!").append(item.range()).append("</c:f></c:numRef></c:val>")
                    .append("</c:ser>\n");
        }
        xml.append("<c:axId val=\"10\"/><c:axId val=\"20\"/></c:lineChart>\n");
        xml.append(chartAxes()).append(chartSpaceFooter());
        return xml.toString();
    }

    private String chartSpaceHeader(String title) {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <c:chartSpace xmlns:c="http://schemas.openxmlformats.org/drawingml/2006/chart" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                <c:chart><c:title><c:tx><c:rich><a:bodyPr/><a:lstStyle/><a:p><a:r><a:t>%s</a:t></a:r></a:p></c:rich></c:tx></c:title>
                <c:plotArea><c:layout/>
                """.formatted(escapeXml(title));
    }

    private String chartAxes() {
        return """
                <c:catAx><c:axId val="10"/><c:scaling><c:orientation val="minMax"/></c:scaling><c:axPos val="b"/><c:tickLblPos val="nextTo"/><c:crossAx val="20"/><c:crosses val="autoZero"/></c:catAx>
                <c:valAx><c:axId val="20"/><c:scaling><c:orientation val="minMax"/></c:scaling><c:axPos val="l"/><c:majorGridlines/><c:numFmt formatCode="0.0" sourceLinked="0"/><c:tickLblPos val="nextTo"/><c:crossAx val="10"/><c:crosses val="autoZero"/></c:valAx>
                """;
    }

    private String chartSpaceFooter() {
        return """
                </c:plotArea><c:legend><c:legendPos val="b"/><c:layout/></c:legend><c:plotVisOnly val="1"/></c:chart>
                </c:chartSpace>
                """;
    }

    private String contentTypes() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                <Default Extension="xml" ContentType="application/xml"/>
                <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
                <Override PartName="/xl/drawings/drawing1.xml" ContentType="application/vnd.openxmlformats-officedocument.drawing+xml"/>
                <Override PartName="/xl/charts/chart1.xml" ContentType="application/vnd.openxmlformats-officedocument.drawingml.chart+xml"/>
                <Override PartName="/xl/charts/chart2.xml" ContentType="application/vnd.openxmlformats-officedocument.drawingml.chart+xml"/>
                <Override PartName="/xl/charts/chart3.xml" ContentType="application/vnd.openxmlformats-officedocument.drawingml.chart+xml"/>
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
                <sheets>
                <sheet name="Летопись" sheetId="1" r:id="rId1"/>
                <sheet name="Расчет средних значений" sheetId="2" r:id="rId2"/>
                </sheets>
                <calcPr calcMode="auto" fullCalcOnLoad="1" forceFullCalc="1"/>
                </workbook>
                """;
    }

    private String workbookRelationships() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
                <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
                </Relationships>
                """;
    }

    private String calculationSheetRelationships() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/drawing" Target="../drawings/drawing1.xml"/>
                </Relationships>
                """;
    }

    private String drawingRelationships() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/chart" Target="../charts/chart1.xml"/>
                <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/chart" Target="../charts/chart2.xml"/>
                <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/chart" Target="../charts/chart3.xml"/>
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
                <cellXfs count="3"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/><xf numFmtId="2" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/></cellXfs>
                </styleSheet>
                """;
    }

    private StringBuilder worksheetHeader() {
        return new StringBuilder("""
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                """);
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

    private record Series(String name, String range) {
    }
}
