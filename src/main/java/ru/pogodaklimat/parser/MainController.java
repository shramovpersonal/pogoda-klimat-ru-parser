package ru.pogodaklimat.parser;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import ru.pogodaklimat.parser.model.ChronicleTable;
import ru.pogodaklimat.parser.model.StationOption;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class MainController {
    private static final String APP_TITLE = "pogodaiklimat.ru PARSER";
    private static final String CALCULATION_FILE_PREFIX = "расчет_";

    @FXML
    private TextField cityField;
    @FXML
    private Button searchButton;
    @FXML
    private ComboBox<StationOption> stationComboBox;
    @FXML
    private Button loadButton;
    @FXML
    private Button exportButton;
    @FXML
    private Button calculationExportButton;
    @FXML
    private Label statusLabel;
    @FXML
    private Label tableTitleLabel;
    @FXML
    private Label rowsLabel;
    @FXML
    private TableView<List<String>> chronicleTableView;

    private final PogodaKlimatClient client = new PogodaKlimatClient();
    private final ExcelExporter exporter = new ExcelExporter();
    private final CalculatedExcelExporter calculatedExporter = new CalculatedExcelExporter();
    private ChronicleTable currentTable;

    @FXML
    private void initialize() {
        stationComboBox.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) ->
                loadButton.setDisable(newValue == null));
        cityField.setOnAction(event -> onSearchStations());
        resetTable();
    }

    @FXML
    private void onSearchStations() {
        String query = cityField.getText().trim();
        if (query.length() < 2) {
            showMessage(Alert.AlertType.INFORMATION, "Введите минимум 2 символа названия города.");
            return;
        }

        resetTable();
        stationComboBox.getItems().clear();

        runTask(
                "Ищу станции...",
                () -> client.searchStations(query),
                stations -> {
                    stationComboBox.setItems(FXCollections.observableArrayList(stations));
                    if (!stations.isEmpty()) {
                        stationComboBox.getSelectionModel().selectFirst();
                        statusLabel.setText("Найдено вариантов: " + stations.size() + ". Выберите станцию и загрузите летопись.");
                    } else {
                        statusLabel.setText("По запросу ничего не найдено.");
                    }
                }
        );
    }

    @FXML
    private void onLoadChronicle() {
        StationOption station = stationComboBox.getSelectionModel().getSelectedItem();
        if (station == null) {
            showMessage(Alert.AlertType.INFORMATION, "Сначала выберите станцию из списка.");
            return;
        }

        runTask(
                "Загружаю летопись...",
                () -> client.loadTemperatureChronicle(station),
                table -> {
                    currentTable = table;
                    renderTable(table);
                    exportButton.setDisable(false);
                    calculationExportButton.setDisable(false);
                    statusLabel.setText("Летопись загружена. Источник: " + table.sourceUrl());
                }
        );
    }

    @FXML
    private void onExportExcel() {
        if (currentTable == null) {
            showMessage(Alert.AlertType.INFORMATION, "Сначала загрузите летопись.");
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Сохранить таблицу Excel");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Workbook (*.xlsx)", "*.xlsx"));
        chooser.setInitialFileName(fileName(currentTable.stationName()) + ".xlsx");

        File file = chooser.showSaveDialog(exportButton.getScene().getWindow());
        if (file == null) {
            return;
        }

        try {
            Path path = ensureXlsxExtension(file).toPath();
            exporter.save(currentTable, path);
            statusLabel.setText("Файл сохранен: " + path);
        } catch (Exception exception) {
            showMessage(Alert.AlertType.ERROR, "Не удалось сохранить файл: " + exception.getMessage());
        }
    }

    @FXML
    private void onExportCalculationExcel() {
        if (currentTable == null) {
            showMessage(Alert.AlertType.INFORMATION, "Сначала загрузите летопись.");
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Сохранить Excel с расчетами");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Workbook (*.xlsx)", "*.xlsx"));
        chooser.setInitialFileName(CALCULATION_FILE_PREFIX + fileName(currentTable.stationName()) + ".xlsx");

        File file = chooser.showSaveDialog(calculationExportButton.getScene().getWindow());
        if (file == null) {
            return;
        }

        try {
            Path path = ensureXlsxExtension(file).toPath();
            calculatedExporter.save(currentTable, path);
            statusLabel.setText("Файл с расчетами сохранен: " + path);
        } catch (Exception exception) {
            showMessage(Alert.AlertType.ERROR, "Не удалось сохранить файл с расчетами: " + exception.getMessage());
        }
    }

    @FXML
    private void onFeaturePlaceholder() {
        showMessage(Alert.AlertType.INFORMATION, "Будет реализовано позже.");
    }

    private <T> void runTask(String runningText, TaskAction<T> action, TaskSuccess<T> success) {
        searchButton.setDisable(true);
        loadButton.setDisable(true);
        exportButton.setDisable(currentTable == null);
        calculationExportButton.setDisable(currentTable == null);
        statusLabel.setText(runningText);

        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return action.run();
            }
        };

        task.setOnSucceeded(event -> {
            searchButton.setDisable(false);
            loadButton.setDisable(stationComboBox.getSelectionModel().getSelectedItem() == null);
            exportButton.setDisable(currentTable == null);
            calculationExportButton.setDisable(currentTable == null);
            success.accept(task.getValue());
        });
        task.setOnFailed(event -> {
            searchButton.setDisable(false);
            loadButton.setDisable(stationComboBox.getSelectionModel().getSelectedItem() == null);
            exportButton.setDisable(currentTable == null);
            calculationExportButton.setDisable(currentTable == null);
            Throwable error = task.getException();
            statusLabel.setText("Ошибка: " + error.getMessage());
            showMessage(Alert.AlertType.ERROR, "Операция не выполнена: " + error.getMessage());
        });

        Thread worker = new Thread(task, "pogoda-klimat-worker");
        worker.setDaemon(true);
        worker.start();
    }

    private void renderTable(ChronicleTable table) {
        chronicleTableView.getColumns().clear();
        List<String> headers = table.headers();
        for (int index = 0; index < headers.size(); index++) {
            int columnIndex = index;
            TableColumn<List<String>, String> column = new TableColumn<>(headers.get(index));
            column.setCellValueFactory(data -> {
                List<String> row = data.getValue();
                String value = columnIndex < row.size() ? row.get(columnIndex) : "";
                return new ReadOnlyStringWrapper(value);
            });
            column.setPrefWidth(index == 0 ? 72 : 76);
            chronicleTableView.getColumns().add(column);
        }

        chronicleTableView.setItems(FXCollections.observableArrayList(table.rows()));
        tableTitleLabel.setText(table.title());
        rowsLabel.setText("Строк: " + table.rows().size() + ". Значение 999.9 на сайте означает отсутствие данных.");
    }

    private void resetTable() {
        currentTable = null;
        exportButton.setDisable(true);
        calculationExportButton.setDisable(true);
        tableTitleLabel.setText("Таблица появится после загрузки летописи");
        rowsLabel.setText("");
        chronicleTableView.getColumns().clear();
        chronicleTableView.setItems(FXCollections.observableArrayList(new ArrayList<>()));
    }

    private String fileName(String value) {
        String normalized = value.replaceAll("[^\\p{IsAlphabetic}\\p{IsDigit}._-]+", "_");
        return normalized.isBlank() ? "letopis_pogody" : normalized;
    }

    private File ensureXlsxExtension(File file) {
        if (file.getName().toLowerCase().endsWith(".xlsx")) {
            return file;
        }
        return new File(file.getParentFile(), file.getName() + ".xlsx");
    }

    private void showMessage(Alert.AlertType type, String text) {
        Platform.runLater(() -> {
            Alert alert = new Alert(type);
            alert.setTitle(APP_TITLE);
            alert.setHeaderText(null);
            alert.setContentText(text);
            alert.showAndWait();
        });
    }

    @FunctionalInterface
    private interface TaskAction<T> {
        T run() throws Exception;
    }

    @FunctionalInterface
    private interface TaskSuccess<T> {
        void accept(T value);
    }
}
