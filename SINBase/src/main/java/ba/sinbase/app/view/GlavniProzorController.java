package ba.sinbase.app.view;

import ba.sinbase.app.viewmodel.GlavniProzorViewModel;
import javafx.stage.Stage;

import java.util.Objects;

public final class GlavniProzorController {
    private final GlavniProzorViewModel viewModel;

    public GlavniProzorController(GlavniProzorViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel);
    }

    public void povezi(Stage stage) {
        Objects.requireNonNull(stage).titleProperty().bind(viewModel.naslovProperty());
    }
}
