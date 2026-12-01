package tn.mhenni.metrocarnet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Tests locaux (clic droit › Run 'TarifTest' dans Android Studio). */
public class TarifTest {

    @Test
    public void sayadaLaFaculteAllerRetour() {
        // Sayada = position 11, La Faculté = position 16 dans @array/gares
        int gares = Tarif.nbGares(11, 16);
        assertEquals(5, gares);
        assertEquals(1200, Tarif.prixUnitaire(gares));
        assertEquals(2400, Tarif.prixTotal(gares, true));
        assertEquals("2,400 DT", Tarif.formatDt(Tarif.prixTotal(gares, true)));
        assertEquals(25, Tarif.dureeMinutes(gares));
        assertEquals("2,8 kg", Tarif.formatKg(Tarif.co2Kg(gares, true)));
    }

    @Test
    public void tranchesTarifaires() {
        assertEquals(700, Tarif.prixUnitaire(1));
        assertEquals(700, Tarif.prixUnitaire(3));
        assertEquals(1200, Tarif.prixUnitaire(4));
        assertEquals(1200, Tarif.prixUnitaire(7));
        assertEquals(1800, Tarif.prixUnitaire(8));
        assertEquals(1800, Tarif.prixUnitaire(23));
        assertEquals(0, Tarif.prixUnitaire(0));
    }

    @Test
    public void totalCarnet() {
        // 2,400 + 1,800 + 3,200 = 7,400 DT
        assertEquals("7,400 DT", Tarif.formatDt(2400 + 1800 + 3200));
        assertEquals("0,000 DT", Tarif.formatDt(0));
    }

    @Test
    public void formats() {
        assertEquals("30/11/2026", Tarif.isoVersFr("2026-11-30"));
        assertEquals("08:05", Tarif.ajouterMinutes("07:40", 25));
        assertEquals("00:10", Tarif.ajouterMinutes("23:50", 20));
        assertEquals("5,2 h", Tarif.formatHeures(312));
        assertEquals("0 h", Tarif.formatHeures(0));
    }

    @Test
    public void montantRecharge() {
        assertEquals(12500, Tarif.parseMontant("12,5"));
        assertEquals(12500, Tarif.parseMontant("12.500"));
        assertEquals(5000, Tarif.parseMontant(" 5 "));
        assertEquals(1, Tarif.parseMontant("0,001"));
        assertEquals(200000, Tarif.parseMontant("200"));
        assertEquals(-1, Tarif.parseMontant("200,001"));
        assertEquals(-1, Tarif.parseMontant("0"));
        assertEquals(-1, Tarif.parseMontant("1,2345"));
        assertEquals(-1, Tarif.parseMontant("-5"));
        assertEquals(-1, Tarif.parseMontant(""));
        assertEquals(-1, Tarif.parseMontant("abc"));
    }

    @Test
    public void telephone() {
        assertTrue(Tarif.telephoneValide("22 456 789"));
        assertTrue(Tarif.telephoneValide("98123456"));
        assertFalse(Tarif.telephoneValide("22 45"));
        assertFalse(Tarif.telephoneValide("2245678a"));
        assertFalse(Tarif.telephoneValide(""));
    }
}
