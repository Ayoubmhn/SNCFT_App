package tn.mhenni.metrocarnet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SecuriteTest {

    @Test
    public void bonMotDePasseAccepte() {
        String sel = Securite.nouveauSel();
        String h = Securite.empreinte("Sayada2026", sel);
        assertTrue(Securite.verifier("Sayada2026", sel, h));
        assertFalse(Securite.verifier("sayada2026", sel, h));
        assertFalse(Securite.verifier("", sel, h));
    }

    @Test
    public void selDifferentEmpreinteDifferente() {
        String sel1 = Securite.nouveauSel();
        String sel2 = Securite.nouveauSel();
        assertNotEquals(sel1, sel2);
        assertNotEquals(Securite.empreinte("Sayada2026", sel1), Securite.empreinte("Sayada2026", sel2));
        assertEquals(64, Securite.empreinte("Sayada2026", sel1).length()); // 256 bits en hex
    }

    @Test
    public void email() {
        assertEquals("amine.hamdi@etudiant-fsm.u-monastir.tn",
                Securite.normaliserEmail("  Amine.Hamdi@Etudiant-FSM.U-Monastir.tn "));
        assertTrue(Securite.emailValide("amine@gmail.com"));
        assertFalse(Securite.emailValide("amine@gmail"));
        assertFalse(Securite.emailValide("amine gmail.com"));
        assertFalse(Securite.emailValide(""));
    }

    @Test
    public void motDePasse() {
        assertTrue(Securite.motDePasseValide("metro2026"));
        assertFalse(Securite.motDePasseValide("metro26"));      // trop court
        assertFalse(Securite.motDePasseValide("metrosahel"));   // pas de chiffre
        assertFalse(Securite.motDePasseValide("12345678"));     // pas de lettre
    }
}
