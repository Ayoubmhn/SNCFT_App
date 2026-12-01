package tn.mhenni.metrocarnet;

/**
 * Règles de calcul du métro du Sahel (Java pur, sans dépendance Android :
 * testable avec JUnit dans app/src/test).
 *
 * Les montants sont manipulés en millimes entiers (1 DT = 1 000 millimes)
 * pour éviter les erreurs d’arrondi des double.
 */
public final class Tarif {

    /** Abonnement étudiant mensuel : 35,000 DT − 30 %. */
    public static final int ABONNEMENT_ETUDIANT_MILLIMES = 24500;

    /** Durée moyenne entre deux gares, en minutes. */
    public static final double MINUTES_PAR_GARE = 4.9;

    /** CO₂ évité par gare et par trajet par rapport à une voiture, en kg. */
    public static final double CO2_PAR_GARE_KG = 0.28;

    private Tarif() { }

    /** Nombre de gares parcourues entre deux positions de la liste. */
    public static int nbGares(int positionDepart, int positionArrivee) {
        return Math.abs(positionArrivee - positionDepart);
    }

    /** Prix d’un aller simple : 1–3 gares = 0,700 ; 4–7 = 1,200 ; 8 et plus = 1,800 DT. */
    public static int prixUnitaire(int nbGares) {
        if (nbGares <= 0) return 0;
        if (nbGares <= 3) return 700;
        if (nbGares <= 7) return 1200;
        return 1800;
    }

    /** Nombre de trajets effectués : 2 pour un aller-retour. */
    public static int nbTrajets(boolean allerRetour) {
        return allerRetour ? 2 : 1;
    }

    public static int prixTotal(int nbGares, boolean allerRetour) {
        return prixUnitaire(nbGares) * nbTrajets(allerRetour);
    }

    /** Durée estimée d’un trajet (un sens), arrondie à la minute. */
    public static int dureeMinutes(int nbGares) {
        return (int) Math.round(nbGares * MINUTES_PAR_GARE);
    }

    public static double co2Kg(int nbGares, boolean allerRetour) {
        return nbGares * CO2_PAR_GARE_KG * nbTrajets(allerRetour);
    }

    /** 2400 → "2,400 DT" (format tunisien à trois décimales). */
    public static String formatDt(long millimes) {
        String signe = millimes < 0 ? "-" : "";
        long abs = Math.abs(millimes);
        return signe + (abs / 1000) + "," + String.format(java.util.Locale.ROOT, "%03d", abs % 1000) + " DT";
    }

    /** 2.8 → "2,8 kg" ; 12.0 → "12 kg". */
    public static String formatKg(double kg) {
        double arrondi = Math.round(kg * 10) / 10.0;
        if (arrondi == Math.floor(arrondi)) {
            return ((long) arrondi) + " kg";
        }
        return String.format(java.util.Locale.ROOT, "%.1f", arrondi).replace('.', ',') + " kg";
    }

    /** 312 minutes → "5,2 h" ; 0 → "0 h". */
    public static String formatHeures(int minutes) {
        double h = Math.round(minutes / 6.0) / 10.0;
        if (h == Math.floor(h)) return ((long) h) + " h";
        return String.format(java.util.Locale.ROOT, "%.1f", h).replace('.', ',') + " h";
    }

    /** Ajoute des minutes à une heure "HH:mm" (utilisé pour l’heure d’arrivée du SMS). */
    public static String ajouterMinutes(String heure, int minutes) {
        String[] p = heure.split(":");
        int total = (Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]) + minutes) % (24 * 60);
        return String.format(java.util.Locale.ROOT, "%02d:%02d", total / 60, total % 60);
    }

    /** "2026-11-30" → "30/11/2026". La base stocke l’ISO pour trier par date. */
    public static String isoVersFr(String iso) {
        String[] p = iso.split("-");
        return p[2] + "/" + p[1] + "/" + p[0];
    }

    /** Recharge maximale autorisée en une fois : 200,000 DT. */
    public static final int RECHARGE_MAX_MILLIMES = 200000;

    /**
     * "12,5" ou "12.500" → 12500 millimes.
     * Retourne -1 si la saisie est vide, mal formée, a plus de 3 décimales,
     * est nulle ou dépasse RECHARGE_MAX_MILLIMES.
     */
    public static int parseMontant(String saisie) {
        if (saisie == null) return -1;
        String s = saisie.trim().replace(',', '.');
        if (!s.matches("\\d{1,3}(\\.\\d{1,3})?")) return -1;
        String[] p = s.split("\\.");
        int dinars = Integer.parseInt(p[0]);
        int millimes = 0;
        if (p.length == 2) {
            String dec = (p[1] + "00").substring(0, 3);
            millimes = Integer.parseInt(dec);
        }
        int total = dinars * 1000 + millimes;
        return (total <= 0 || total > RECHARGE_MAX_MILLIMES) ? -1 : total;
    }

    /** Numéro tunisien : exactement 8 chiffres, espaces autorisés à la saisie. */
    public static boolean telephoneValide(String saisie) {
        return saisie != null && saisie.replace(" ", "").matches("\\d{8}");
    }
}
