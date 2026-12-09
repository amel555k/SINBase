package ba.sinbase.core.port;

import ba.sinbase.core.forms.PodaciObrasca;

public interface GeneratorPdfObrasca {
    byte[] generisi(PodaciObrasca podaci);
}
