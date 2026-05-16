module ru.pogodaklimat.parser {
    requires javafx.controls;
    requires javafx.fxml;
    requires org.jsoup;


    opens ru.pogodaklimat.parser to javafx.fxml;
    exports ru.pogodaklimat.parser;
    exports ru.pogodaklimat.parser.model;
}
