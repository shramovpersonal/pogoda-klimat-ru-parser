package ru.pogodaklimat.parser;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import ru.pogodaklimat.parser.model.ChronicleTable;
import ru.pogodaklimat.parser.model.StationOption;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PogodaKlimatClient {
    private static final String BASE_URL = "https://www.pogodaiklimat.ru";
    private static final Pattern STATION_ID = Pattern.compile("id=(\\d+)");
    private static final String USER_AGENT = "Mozilla/5.0 (compatible; university-weather-parser/1.0)";

    public List<StationOption> searchStations(String query) throws IOException {
        Connection connection = Jsoup.connect(BASE_URL + "/archive.php")
                .userAgent(USER_AGENT)
                .timeout(25_000)
                .method(Connection.Method.POST);

        if (query.matches("[A-Za-z0-9]{3,5}")) {
            connection.data("s_wmo", query);
        } else {
            connection.data("s_name", query);
        }

        Document document = connection.post();
        Elements links = document.select("a[href~=/weather\\.php\\?id=\\d+]");
        Map<String, StationOption> stations = new LinkedHashMap<>();

        for (Element link : links) {
            Matcher matcher = STATION_ID.matcher(link.attr("href"));
            if (!matcher.find()) {
                continue;
            }

            String id = matcher.group(1);
            String name = link.text().replaceAll("\\s+", " ").trim();
            if (!name.isBlank()) {
                stations.putIfAbsent(id, new StationOption(id, name, BASE_URL + "/weather.php?id=" + id));
            }
        }

        return List.copyOf(stations.values());
    }

    public ChronicleTable loadTemperatureChronicle(StationOption station) throws IOException {
        String sourceUrl = BASE_URL + "/history/" + station.id() + ".htm";
        Document document = Jsoup.connect(sourceUrl)
                .userAgent(USER_AGENT)
                .timeout(25_000)
                .get();

        Element titleElement = document.selectFirst(".chronicle-title");
        Element leftTable = document.selectFirst(".chronicle-table-left-column table");
        Element dataTable = document.selectFirst(".chronicle-table table");

        if (titleElement == null || leftTable == null || dataTable == null) {
            throw new IOException("На странице станции не найдена таблица летописи.");
        }

        List<String> years = readColumn(leftTable.select("tr"));
        List<List<String>> valueRows = readRows(dataTable.select("tr"));
        if (years.isEmpty() || valueRows.size() < 2) {
            throw new IOException("Таблица летописи пуста или имеет неизвестный формат.");
        }

        List<String> columns = valueRows.get(0);
        List<List<String>> rows = new ArrayList<>();
        int rowCount = Math.min(years.size() - 1, valueRows.size() - 1);
        for (int index = 0; index < rowCount; index++) {
            List<String> row = new ArrayList<>();
            row.add(years.get(index + 1));
            row.addAll(valueRows.get(index + 1));
            rows.add(List.copyOf(row));
        }

        return new ChronicleTable(
                titleElement.text().trim(),
                station.name(),
                sourceUrl,
                List.copyOf(columns),
                List.copyOf(rows)
        );
    }

    private List<String> readColumn(Elements rows) {
        List<String> values = new ArrayList<>();
        for (Element row : rows) {
            values.add(row.text().trim());
        }
        return values;
    }

    private List<List<String>> readRows(Elements rows) {
        List<List<String>> result = new ArrayList<>();
        for (Element row : rows) {
            Elements cells = row.select("td");
            if (cells.isEmpty()) {
                continue;
            }

            List<String> values = new ArrayList<>();
            for (Element cell : cells) {
                values.add(cell.text().trim());
            }
            result.add(List.copyOf(values));
        }
        return result;
    }
}
