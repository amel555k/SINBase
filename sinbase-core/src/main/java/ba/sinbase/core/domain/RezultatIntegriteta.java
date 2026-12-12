package ba.sinbase.core.domain;

import java.util.List;

public record RezultatIntegriteta(boolean ispravno, List<String> nalazi) {
    public RezultatIntegriteta {
        nalazi = List.copyOf(nalazi);
    }
}
