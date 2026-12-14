package ba.sinbase.core.port;

import ba.sinbase.core.ponude.PodaciPdfPonude;

public interface GeneratorPdfPonude {
    byte[] generisi(PodaciPdfPonude podaci);
}
