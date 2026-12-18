package ba.sinbase.core.domain;

public record FiksnaNaknada(String kod, String naziv, Novac iznos, Novac zadaniIznos) {
    public FiksnaNaknada(String kod, String naziv, Novac iznos) {
        this(kod, naziv, iznos, iznos);
    }
}
