# Kalkulator - pravila kalkulisanja
### Kalkulator se sastoji od 2 izvora izračuna:

* fiksne vrijednosti

tabelarne vrijednosti



### Fiksne vrijednosti su:

* Taksa
* Vodoprivreda
* AMK
* Potvrda o registraciji
* Tehnički pregled
* Potvrda o vlasništvu
* Bankovna provizija
* Registracijske oznake
* Stiker




### Tabelarne vrijednosti za sve tri vrste vozila su:

* Putarina
* Zaštita okoline
* Polisa (premija)
* Porez (ako je putničko vozilo)

## 0\. pravilo: postoje dvije vrste izračunavanja:

### 0.1 Promjena Vlasnika

kod promjene vlasnika (po klijentovom zahtjevu) se daju sljedeće opcije

* Taksa (uvijek je uračunata)
* Potvrda o registtraciji (uvijek je uračunata)
* Potvrtda o vlasništvu (checkbox da li se u tom trenutku računa ili ne)
* Registracijske oznake (checkbox da li se u tom trenutku računa ili ne)
* Bankovna prozivizija (uvijek je uračunata)
* Polisa (textbox u kojem se unosi cifra u KM.kf)

### 0.2 Produženje (klasični kalkulator)

(ovdje ću navesti samo redoslijed šta se gleda koje )

primjer: imamo automobil koji se prvi put registruje (polisa je 0%, P6)

Vrsta: putnički automobil M1
Godina proizv. : 2002.
Vrsta pogona: benzin
Zapremina motora: 1397 cm3
Snaga (kW): 44 kW

 1. Putarina (60%, tabela)
    [LEGENDA: gledaju se kolone i redovi sa vrijednostima u KM, ne sa zaglavljiima]
    gleda se vrsta pogona i zapremina motora
    benzin + 1397 -\> 1. tabela, 2. red, 2. kolona -\> 36.00

 2. Putarina (60%, tabela)
    gleda se vrsta pogona i zapremina motora
    benzin + 1397 -\> 1. tabela, 2. red, 3. kolona -\> 24.00

 3. Taksa (uvijek ide, nebitno koja vrsta vozila i koji put po redu ) -\> 20.00

 4. Vodoprivreda (uvijek ide, nebitno koja vrsta vozila i koji put po redu ) -\> 20.00

 5. Zaštita okoliša (tabela)
    gleda se Godina proizv. i vrsta pogona
    2002 + benzin -\> 13. tabela, 6. red, 2. kolona -\> 19.95

 6. AMK (fiksna cijena za putničke automobile ) -\> 8.00

 7. Potvrda o registraciji (checkbox u zavisnosti da li je prvi put ili ne, ovdje je prvi put) -\> 5.00

 8. Tehnički pregled
    gleda se pogon
    benzin -\> 87.00

 9. Potvrda o vlasništvu (checkbox u zavisnosti da li je prvi put ili ne, ovdje je prvi put) -\> 5.00

10. Bankovna prozivizija (uvijek ide, nebitno koja vrsta vozila i koji put po redu) -\> 15.00

11. Reg. tablice (checkbox u zavisnosti da li je prvi put ili ne, ovdje je prvi put) -\> 20.00

12. Stiker (uvijek ide, nebitno koja vrsta vozila i koji put po redu) -\> 5.00

13. Polisa (tabela)
    [LEGENDA: kolone se broje samo P kolone (od P14 do P1)]
    ovdje se gleda snaga motora (kW), premija vrsta vozila
    44 + P1 (0%)  + M1 putničko -\>  16. tabela, 3. red, 9. kolona -\> 421.00

    1. Porez (tabela i samo za putničke automobile)
       gleda se zapremina motora i  godini proizvodnje
       1397 + 2002 -\> 21. tabela, 1. red, 2. kolona -\> 30.00

       ## UKUPNO: 715.95

       [NAPOMENA: premijski razredi se gledaju od P6 do P1
       P6 je 0% premije (100% cijena), P5 10% (90% cijena), ... P1 50% (50% cijena)]
       2. put Isto auto iste specifikacije samo je sada premijski razred P5 (10%)

        3. putarina (60%) -\> ista kao gore -\> 36.00

        4. putarina (40%) -\> ista gore -\> 24.00

        5. Taksa (ide uvijek) -\> 20.00

        6. Vodoprivreda (ide uvijek) -\> 20.00

        7. Zaštita okoliša (ista) -\> 19.95

        8. AMK (ide uvijek, cijena putničkih) -\> 8.00

        9. Potvrda o registraciji (checkbox ugasen, jer nije prvi put) -\> 0.00

       10. Tehnički pregled (benzin) -\> 87.00

       11. Potvrda o vlasništvu (checkbox ugasen, jer nije prvi put) -\> 0.00

       12. Bankovna provizija (uvijek) -\> 15.00

       11\. Reg. tablice (checkbox ugasen, jer nije prvi put) -\> 0.00
       12. Stiker (uvijek) -\> 5.00
       13. Polisa (tabela se pomjera za jednu kolonu prema desno sa P6 na P5)
       onda 16. tabela, 3. red, 10. kolona -\> 379.00
       14. Porez (isti jer auto svojim ikrementom starosti ne pomjera se ni sa jednog praga opcenito) -\> 30.00

       ## UKUPNO: 643.95

       Redoslijed Sučelja i vrsta inputBoxova

       1. Biranje jedne od 3 vrste vozila
          Automobil          Teretno Vozilo        Autobus

          0.1 Automobil sučelje
          0.1.1 POGON (ListBox između Dizel, Benzin , Plin/Hibrid/EV)
          0.1.2 Godina Proizv (TextBox koji provjerava raspon izmedju 1930. i godine koja je sada)
          0.1.3 Zapremina motora (TextBox koji provjerava da je broj \> 0)
          0.1.4 Snaga (kW) (TextBox koji provjerava da je broj \> 0)
          0.1.5 Premijski Razred (ListBox koji ima P14, P13, P12 ... P2, P1)
          0.1.6 CheckBox za Potvrdu o vlasništvu
          0.1.7 CheckBox za Potvrdu o registraciji
          0.1.8 CheckBox za Registracjske tablice

          0.2 Teretno vozilo sučelje
          0.2.1 POGON (ListBox između Dizel, Benzin , Plin/Hibrid/EV)
          0.2.2 Godina Proizv (TextBox koji provjerava raspon izmedju 1930. i godine koja je sada)
          0.2.3 Zapremina motora (TextBox koji provjerava da je broj \> 0)
          0.2.4 Snaga (kW) (TextBox koji provjerava da je broj \> 0)
          0.2.5 Premijski Razred (ListBox koji ima P14, P13, P12 ... P2, P1)
          0.2.6 najveća dopuštena masa (TextBox koji provjerava da li je broj \> 0)
          0.2.7 kategorija vozila (ListBox N1, N2, N3)
          0.2.8 Broj Osovina (Bude vidljiv i operabilan ako je izabran N3 u 0.1.7, list box sa izborima: 2 osovine, 3 osovine, 4 i više)
          0.2.9   CheckBox za Potvrdu o vlasništvu
          0.2.10 CheckBox za Potvrdu o registraciji
          0.2.11 CheckBox za Registracjske tablice


          0.3 Autobusi sučelje
          0.3.1 POGON (ListBox između Dizel, Benzin , Plin/Hibrid/EV)
          0.3.2 Godina Proizv (TextBox koji provjerava raspon izmedju 1930. i godine koja je sada)
          0.3.3 Zapremina motora (TextBox koji provjerava da je broj \> 0)
          0.3.4 Snaga (kW) (TextBox koji provjerava da je broj \> 0)
          0.3.5 Premijski Razred (ListBox koji ima P14, P13, P12 ... P2, P1)
          0.3.6 Najveća Dozvoljena masa (TextBox koji provjerava da li je broj \> 0)
          0.3.7 Broj osovina (pošto nema razlike između M1 i M2, samo se bira ListBoxom vrijednostima 2 , 3 i 4 osovine)
          0.3.8 Broj registrovanih mjesta (TextBox gdje se provjerava da li je broj \> 0)
          0.3.9 CheckBox za Potvrdu o vlasništvu
          0.3.10 CheckBox za Potvrdu o registraciji
          0.3.11 CheckBox za Registracjske tablice


          [Napomena za premiju Autobusa: uzima se fiksna cijena + (broj reg. mjesta \* cijena po registrovanom mjestu) unutar iste kolone]


1. Promjena vlasništva sučelje 
[ Pošto se uvijek uračunavaju Taksa Potvrda o registraciji, Bankovna provizija, njih ne spominjemo ali su dio pozadinskog uračunavanja]
1.1 CheckBox za Potvrdu o vlasništvu
1.2 CheckBox za Registracijske Tablice
1.3 Polisa (TextBox u koji se kuca vrijednost u KM-u i provjerava se da li je >= 0)

ovaj kalkulator je klijent zahtjevao jer je brz u rukovanju i sabira fiksne cijene navedenih stavki + iznos Polise koji on sam unosi