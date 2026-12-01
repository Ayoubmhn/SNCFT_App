package tn.mhenni.metrocarnet;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Locale;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Règles de compte (Java pur, testable avec JUnit).
 * Le mot de passe n’est jamais stocké : seule son empreinte PBKDF2 salée l’est.
 */
public final class Securite {

    private static final String ALGO = "PBKDF2WithHmacSHA1"; // disponible dès l’API 10
    private static final int ITERATIONS = 10000;
    private static final int TAILLE_CLE = 256;              // bits
    private static final int TAILLE_SEL = 16;               // octets

    public static final int MDP_MIN = 8;

    private Securite() { }

    /** Sel aléatoire, en hexadécimal, différent pour chaque compte. */
    public static String nouveauSel() {
        byte[] sel = new byte[TAILLE_SEL];
        new SecureRandom().nextBytes(sel);
        return hex(sel);
    }

    /** Empreinte PBKDF2 du mot de passe avec le sel donné. */
    public static String empreinte(String motDePasse, String selHex) {
        try {
            KeySpec spec = new PBEKeySpec(motDePasse.toCharArray(), unhex(selHex), ITERATIONS, TAILLE_CLE);
            byte[] cle = SecretKeyFactory.getInstance(ALGO).generateSecret(spec).getEncoded();
            return hex(cle);
        } catch (Exception e) {
            throw new IllegalStateException("PBKDF2 indisponible", e);
        }
    }

    /** Comparaison en temps constant pour ne pas révéler la position d’une différence. */
    public static boolean verifier(String motDePasse, String selHex, String empreinteAttendue) {
        byte[] calculee = empreinte(motDePasse, selHex).getBytes();
        return MessageDigest.isEqual(calculee, empreinteAttendue.getBytes());
    }

    /** L’email sert d’identifiant : sans espaces, en minuscules. */
    public static String normaliserEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean emailValide(String email) {
        return normaliserEmail(email).matches("[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}");
    }

    /** Au moins 8 caractères, dont une lettre et un chiffre. */
    public static boolean motDePasseValide(String mdp) {
        return mdp != null && mdp.length() >= MDP_MIN
                && mdp.matches(".*[A-Za-z].*") && mdp.matches(".*\\d.*");
    }

    private static String hex(byte[] octets) {
        StringBuilder sb = new StringBuilder();
        for (byte b : octets) sb.append(String.format(Locale.ROOT, "%02x", b));
        return sb.toString();
    }

    private static byte[] unhex(String s) {
        byte[] r = new byte[s.length() / 2];
        for (int i = 0; i < r.length; i++) {
            r[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        }
        return r;
    }
}
