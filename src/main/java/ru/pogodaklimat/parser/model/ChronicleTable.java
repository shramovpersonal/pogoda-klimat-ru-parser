package ru.pogodaklimat.parser.model;

import java.util.ArrayList;
import java.util.List;

public record ChronicleTable(
        String title,
        String stationName,
        String sourceUrl,
        List<String> columns,
        List<List<String>> rows
) {
    public List<String> headers() {
        List<String> headers = new ArrayList<>();
        headers.add("год");
        headers.addAll(columns);
        return List.copyOf(headers);
    }
}
