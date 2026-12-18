module sinbase.app {
    requires sinbase.core;
    requires sinbase.context;
    requires java.desktop;
    requires java.prefs;
    requires javafx.controls;
    requires javafx.fxml;

    opens ba.sinbase.app.view to javafx.fxml;
    opens ba.sinbase.app.galerija to javafx.fxml;
    exports ba.sinbase.app;
}