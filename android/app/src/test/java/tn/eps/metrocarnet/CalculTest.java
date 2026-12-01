package tn.eps.metrocarnet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Tests locaux (clic droit › Run 'CalculTest' dans Android Studio). */
public class CalculTest {

    @Test
    public void sayadaLaFaculteAllerRetour() {
        // Sayada = position 11, La Faculté = position 16 dans @array/gares
        int gares = Calcul.nbGares(11, 16);
        assertEquals(5, gares);
        assertEquals(1200, Calcul.prixUnitaire(gares));
        assertEquals(2400, Calcul.prixTotal(gares, true));
        assertEquals("2,400 DT", Calcul.formatDt(Calcul.prixTotal(gares, true)));
        assertEquals(25, Calcul.dureeMinutes(gares));
        assertEquals("2,8 kg", Calcul.formatKg(Calcul.co2Kg(gares, true)));
    }

    @Test
    public void tranchesTarifaires() {
        assertEquals(700, Calcul.prixUnitaire(1));
        assertEquals(700, Calcul.prixUnitaire(3));
        assertEquals(1200, Calcul.prixUnitaire(4));
        assertEquals(1200, Calcul.prixUnitaire(7));
        assertEquals(1800, Calcul.prixUnitaire(8));
        assertEquals(1800, Calcul.prixUnitaire(23));
        assertEquals(0, Calcul.prixUnitaire(0));
    }

    @Test
    public void totalCarnet() {
        // 2,400 + 1,800 + 3,200 = 7,400 DT
        assertEquals("7,400 DT", Calcul.formatDt(2400 + 1800 + 3200));
        assertEquals("0,000 DT", Calcul.formatDt(0));
    }

    @Test
    public void formats() {
        assertEquals("30/11/2026", Calcul.isoVersFr("2026-11-30"));
        assertEquals("08:05", Calcul.ajouterMinutes("07:40", 25));
        assertEquals("00:10", Calcul.ajouterMinutes("23:50", 20));
        assertEquals("5,2 h", Calcul.formatHeures(312));
        assertEquals("0 h", Calcul.formatHeures(0));
    }

    @Test
    public void montantRecharge() {
        assertEquals(12500, Calcul.parseMontant("12,5"));
        assertEquals(12500, Calcul.parseMontant("12.500"));
        assertEquals(5000, Calcul.parseMontant(" 5 "));
        assertEquals(1, Calcul.parseMontant("0,001"));
        assertEquals(200000, Calcul.parseMontant("200"));
        assertEquals(-1, Calcul.parseMontant("200,001"));
        assertEquals(-1, Calcul.parseMontant("0"));
        assertEquals(-1, Calcul.parseMontant("1,2345"));
        assertEquals(-1, Calcul.parseMontant("-5"));
        assertEquals(-1, Calcul.parseMontant(""));
        assertEquals(-1, Calcul.parseMontant("abc"));
    }

    @Test
    public void telephone() {
        assertTrue(Calcul.telephoneValide("22 456 789"));
        assertTrue(Calcul.telephoneValide("98123456"));
        assertFalse(Calcul.telephoneValide("22 45"));
        assertFalse(Calcul.telephoneValide("2245678a"));
        assertFalse(Calcul.telephoneValide(""));
    }
}
