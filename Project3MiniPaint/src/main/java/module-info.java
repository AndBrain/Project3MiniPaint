module main {
    requires javafx.controls;
    requires javafx.fxml;
    requires jdk.xml.dom;

    opens project to javafx.fxml;
    exports project;
}
