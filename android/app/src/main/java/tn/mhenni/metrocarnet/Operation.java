package tn.mhenni.metrocarnet;

/** Une ligne de la table « operations » du wallet. */
public class Operation {

    public static final String RECHARGE = "RECHARGE";
    public static final String ACHAT = "ACHAT";
    public static final String REMBOURSEMENT = "REMBOURSEMENT";

    public long id;
    public String type;
    public String libelle;
    public int montantMillimes;  // positif = crédit, négatif = débit
    public String dateIso;
    public String heure;
}
