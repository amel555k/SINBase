package ba.sinbase.core.port;

import ba.sinbase.core.settings.Postavke;

public interface PostavkeRepository {
    Postavke ucitaj();

    void sacuvaj(Postavke postavke);
}
