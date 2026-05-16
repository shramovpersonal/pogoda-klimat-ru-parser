module ru.pogodaklimat.parser {
    requires javafx.controls;
    requires javafx.fxml;


    opens ru.pogodaklimat.parser to javafx.fxml;
    exports ru.pogodaklimat.parser;
}