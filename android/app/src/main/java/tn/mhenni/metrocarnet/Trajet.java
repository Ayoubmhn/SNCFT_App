package tn.mhenni.metrocarnet;

/** Une ligne de la table « trajets ». */
public class Trajet {

    public long id;              // 0 tant que le trajet n’est pas enregistré
    public String depart;
    public String arrivee;
    public boolean allerRetour;
    public String dateIso;       // "2026-11-30"
    public String heure;         // "07:40"
    public int nbGares;
    public int prixMillimes;     // prix total (× 2 si aller-retour)
    public boolean habituel;
    public String telephone;     // "" si personne n’est prévenu

    public int dureeTotaleMinutes() {
        return Tarif.dureeMinutes(nbGares) * Tarif.nbTrajets(allerRetour);
    }

    public double co2Kg() {
        return Tarif.co2Kg(nbGares, allerRetour);
    }
}
