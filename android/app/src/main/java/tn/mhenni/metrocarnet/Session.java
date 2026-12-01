package tn.mhenni.metrocarnet;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/**
 * Session de l’utilisateur connecté, gardée dans les SharedPreferences :
 * l’utilisateur reste connecté après fermeture de l’application jusqu’à la déconnexion.
 * Seuls l’identifiant et le prénom sont gardés, jamais le mot de passe.
 */
public final class Session {

    private static final String FICHIER = "session";
    private static final String CLE_ID = "utilisateur_id";
    private static final String CLE_NOM = "utilisateur_nom";

    private Session() { }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(FICHIER, Context.MODE_PRIVATE);
    }

    public static void ouvrir(Context c, long id, String nom) {
        prefs(c).edit().putLong(CLE_ID, id).putString(CLE_NOM, nom).apply();
    }

    public static void fermer(Context c) {
        prefs(c).edit().clear().apply();
    }

    /** 0 si personne n’est connecté. */
    public static long utilisateurId(Context c) {
        return prefs(c).getLong(CLE_ID, 0);
    }

    public static String nom(Context c) {
        return prefs(c).getString(CLE_NOM, "");
    }

    public static boolean estConnecte(Context c) {
        return utilisateurId(c) > 0;
    }

    /**
     * À appeler au début de onCreate() de chaque écran protégé.
     * Sans session : renvoie vers la connexion, ferme l’écran et retourne false.
     */
    public static boolean exiger(Activity activite) {
        if (estConnecte(activite)) return true;
        Intent login = new Intent(activite, LoginActivity.class);
        login.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activite.startActivity(login);
        activite.finish();
        return false;
    }
}
