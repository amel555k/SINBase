package devfamily.sinbase.sinbase;

import ba.sinbase.core.backup.RezervneKopijeService;
import ba.sinbase.persistence.SinBaseDatabase;
import ba.sinbase.persistence.SqliteRezervneKopijeRepository;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {
    private RezervneKopijeService rezervneKopijeService;

    @Override
    public void init() {
        SinBaseDatabase database = SinBaseDatabase.podrazumijevana();
        database.migriraj();
        rezervneKopijeService = new RezervneKopijeService(
                new SqliteRezervneKopijeRepository(database));
    }

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 320, 240);
        stage.setTitle("Hello!");
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        if (rezervneKopijeService != null) {
            rezervneKopijeService.napraviAutomatskuKopiju();
        }
    }
}
