open module sinbase.persistence {
    requires java.sql;
    requires sinbase.core;
    requires org.xerial.sqlitejdbc;
    requires flyway.core;

    exports ba.sinbase.persistence;
}
