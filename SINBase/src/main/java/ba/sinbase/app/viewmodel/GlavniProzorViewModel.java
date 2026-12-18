package ba.sinbase.app.viewmodel;

import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;

public final class GlavniProzorViewModel {
    private final ReadOnlyStringWrapper naslov;

    public GlavniProzorViewModel(String naslov) {
        this.naslov = new ReadOnlyStringWrapper(naslov);
    }

    public ReadOnlyStringProperty naslovProperty() {
        return naslov.getReadOnlyProperty();
    }
}
