package ba.sinbase.core.forms;

public sealed interface PodaciObrasca
        permits PodaciIzjaveGubitakPolice, PodaciZahtjevaBonusMalus, PodaciZahtjevaPovratPremije {
    TipObrasca tip();
}
