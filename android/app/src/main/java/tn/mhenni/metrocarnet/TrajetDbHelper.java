package tn.mhenni.metrocarnet;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Base SQLite locale « metro_carnet.db » :
 *  - utilisateurs : comptes (email unique, mot de passe haché + sel) ;
 *  - trajets      : trajets payés, rattachés à un utilisateur ;
 *  - operations   : mouvements du wallet, rattachés à un utilisateur.
 * Chaque requête sur trajets et operations est filtrée par l’utilisateur connecté :
 * un compte ne voit jamais les données d’un autre.
 * Le solde n’est pas stocké : c’est la somme des opérations, donc toujours cohérent.
 */
public class TrajetDbHelper extends SQLiteOpenHelper {

    private static final String DB_NOM = "metro_carnet.db";
    private static final int DB_VERSION = 3;   // v2 : wallet · v3 : comptes utilisateurs

    // ---------- Table utilisateurs ----------
    public static final String TABLE_USR = "utilisateurs";
    public static final String USR_ID = "_id";
    public static final String USR_NOM = "nom";
    public static final String USR_EMAIL = "email";
    public static final String USR_EMPREINTE = "empreinte_mdp";
    public static final String USR_SEL = "sel";
    public static final String USR_CREE_LE = "cree_le";

    private static final String SQL_UTILISATEURS =
            "CREATE TABLE " + TABLE_USR + " ("
                    + USR_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + USR_NOM + " TEXT NOT NULL, "
                    + USR_EMAIL + " TEXT NOT NULL UNIQUE, "
                    + USR_EMPREINTE + " TEXT NOT NULL, "
                    + USR_SEL + " TEXT NOT NULL, "
                    + USR_CREE_LE + " TEXT NOT NULL)";

    /** Colonne ajoutée aux tables trajets et operations. */
    public static final String COL_USER = "utilisateur_id";

    // ---------- Table trajets ----------
    public static final String TABLE = "trajets";
    public static final String COL_ID = "_id";
    public static final String COL_DEPART = "depart";
    public static final String COL_ARRIVEE = "arrivee";
    public static final String COL_ALLER_RETOUR = "aller_retour";
    public static final String COL_DATE = "date_trajet";
    public static final String COL_HEURE = "heure";
    public static final String COL_NB_GARES = "nb_gares";
    public static final String COL_PRIX = "prix_millimes";
    public static final String COL_HABITUEL = "habituel";
    public static final String COL_TELEPHONE = "telephone";

    private static final String SQL_TRAJETS =
            "CREATE TABLE " + TABLE + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_DEPART + " TEXT NOT NULL, "
                    + COL_ARRIVEE + " TEXT NOT NULL, "
                    + COL_ALLER_RETOUR + " INTEGER NOT NULL DEFAULT 0, "
                    + COL_DATE + " TEXT NOT NULL, "
                    + COL_HEURE + " TEXT NOT NULL, "
                    + COL_NB_GARES + " INTEGER NOT NULL, "
                    + COL_PRIX + " INTEGER NOT NULL CHECK (" + COL_PRIX + " > 0), "
                    + COL_HABITUEL + " INTEGER NOT NULL DEFAULT 0, "
                    + COL_TELEPHONE + " TEXT NOT NULL DEFAULT '', "
                    + COL_USER + " INTEGER NOT NULL DEFAULT 0)";

    // ---------- Table operations (wallet) ----------
    public static final String TABLE_OP = "operations";
    public static final String OP_ID = "_id";
    public static final String OP_TYPE = "type";
    public static final String OP_LIBELLE = "libelle";
    public static final String OP_MONTANT = "montant_millimes";
    public static final String OP_DATE = "date_op";
    public static final String OP_HEURE = "heure_op";

    private static final String SQL_OPERATIONS =
            "CREATE TABLE " + TABLE_OP + " ("
                    + OP_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + OP_TYPE + " TEXT NOT NULL, "
                    + OP_LIBELLE + " TEXT NOT NULL, "
                    + OP_MONTANT + " INTEGER NOT NULL CHECK (" + OP_MONTANT + " <> 0), "
                    + OP_DATE + " TEXT NOT NULL, "
                    + OP_HEURE + " TEXT NOT NULL, "
                    + COL_USER + " INTEGER NOT NULL DEFAULT 0)";

    /** Du plus récent au plus ancien. */
    private static final String ORDRE = COL_DATE + " DESC, " + COL_HEURE + " DESC, " + COL_ID + " DESC";

    /** Utilisateur connecté au moment où le helper est créé (0 sur l’écran de connexion). */
    private final long uid;

    public TrajetDbHelper(Context context) {
        super(context, DB_NOM, null, DB_VERSION);
        uid = Session.utilisateurId(context);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_UTILISATEURS);
        db.execSQL(SQL_TRAJETS);
        db.execSQL(SQL_OPERATIONS);
    }

    /** Mise à jour sans perte : chaque version ajoute ce qui lui manque. */
    @Override
    public void onUpgrade(SQLiteDatabase db, int ancienne, int nouvelle) {
        if (ancienne < 2) {
            db.execSQL("CREATE TABLE " + TABLE_OP + " ("
                    + OP_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + OP_TYPE + " TEXT NOT NULL, "
                    + OP_LIBELLE + " TEXT NOT NULL, "
                    + OP_MONTANT + " INTEGER NOT NULL, "
                    + OP_DATE + " TEXT NOT NULL, "
                    + OP_HEURE + " TEXT NOT NULL)");
        }
        if (ancienne < 3) {
            db.execSQL(SQL_UTILISATEURS);
            db.execSQL("ALTER TABLE " + TABLE + " ADD COLUMN " + COL_USER + " INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE " + TABLE_OP + " ADD COLUMN " + COL_USER + " INTEGER NOT NULL DEFAULT 0");
        }
    }

    private String[] argsUid() {
        return new String[]{String.valueOf(uid)};
    }

    private String[] argsIdUid(long id) {
        return new String[]{String.valueOf(id), String.valueOf(uid)};
    }

    // =====================================================================
    // Comptes utilisateurs
    // =====================================================================

    /** Crée un compte. Retourne son identifiant, ou -1 si l’email est déjà utilisé. */
    public long inscrire(String nom, String email, String motDePasse) {
        String sel = Securite.nouveauSel();
        ContentValues v = new ContentValues();
        v.put(USR_NOM, nom.trim());
        v.put(USR_EMAIL, Securite.normaliserEmail(email));
        v.put(USR_EMPREINTE, Securite.empreinte(motDePasse, sel));
        v.put(USR_SEL, sel);
        v.put(USR_CREE_LE, maintenant()[0]);
        // insert() renvoie -1 si la contrainte UNIQUE sur l’email est violée
        return getWritableDatabase().insert(TABLE_USR, null, v);
    }

    public boolean emailExiste(String email) {
        try (Cursor c = getReadableDatabase().query(TABLE_USR, new String[]{USR_ID},
                USR_EMAIL + " = ?", new String[]{Securite.normaliserEmail(email)},
                null, null, null)) {
            return c.moveToFirst();
        }
    }

    /**
     * Vérifie email + mot de passe. Retourne {id, nom} si c’est correct, null sinon.
     * Le message d’erreur ne dit pas lequel des deux est faux.
     */
    public String[] connecter(String email, String motDePasse) {
        try (Cursor c = getReadableDatabase().query(TABLE_USR,
                new String[]{USR_ID, USR_NOM, USR_EMPREINTE, USR_SEL},
                USR_EMAIL + " = ?", new String[]{Securite.normaliserEmail(email)},
                null, null, null)) {
            if (!c.moveToFirst()) return null;
            String empreinte = c.getString(2);
            String sel = c.getString(3);
            if (!Securite.verifier(motDePasse, sel, empreinte)) return null;
            return new String[]{String.valueOf(c.getLong(0)), c.getString(1)};
        }
    }

    // =====================================================================
    // Wallet
    // =====================================================================

    public long soldeMillimes() {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT COALESCE(SUM(" + OP_MONTANT + "), 0) FROM " + TABLE_OP
                        + " WHERE " + COL_USER + " = ?", argsUid())) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }

    public void recharger(int montantMillimes, String libelle) {
        ajouterOperation(getWritableDatabase(), Operation.RECHARGE, libelle, montantMillimes);
    }

    public List<Operation> operations() {
        List<Operation> liste = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(TABLE_OP, null, COL_USER + " = ?", argsUid(),
                null, null, OP_ID + " DESC")) {
            while (c.moveToNext()) {
                Operation o = new Operation();
                o.id = c.getLong(c.getColumnIndexOrThrow(OP_ID));
                o.type = c.getString(c.getColumnIndexOrThrow(OP_TYPE));
                o.libelle = c.getString(c.getColumnIndexOrThrow(OP_LIBELLE));
                o.montantMillimes = c.getInt(c.getColumnIndexOrThrow(OP_MONTANT));
                o.dateIso = c.getString(c.getColumnIndexOrThrow(OP_DATE));
                o.heure = c.getString(c.getColumnIndexOrThrow(OP_HEURE));
                liste.add(o);
            }
        }
        return liste;
    }

    private void ajouterOperation(SQLiteDatabase db, String type, String libelle, int montant) {
        if (montant == 0) return;
        String[] dh = maintenant();
        ContentValues v = new ContentValues();
        v.put(OP_TYPE, type);
        v.put(OP_LIBELLE, libelle);
        v.put(OP_MONTANT, montant);
        v.put(OP_DATE, dh[0]);
        v.put(OP_HEURE, dh[1]);
        v.put(COL_USER, uid);
        db.insert(TABLE_OP, null, v);
    }

    /** {"2026-12-01", "07:40"} */
    private static String[] maintenant() {
        Calendar c = Calendar.getInstance();
        return new String[]{
                String.format(Locale.ROOT, "%04d-%02d-%02d",
                        c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)),
                String.format(Locale.ROOT, "%02d:%02d",
                        c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))};
    }

    // =====================================================================
    // Trajets payés avec le wallet (transactions SQL : tout ou rien)
    // =====================================================================

    /** Débite le wallet et enregistre le trajet. Retourne false si le solde est insuffisant. */
    public boolean payerEtAjouter(Trajet t, String libelle) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (soldeMillimes() < t.prixMillimes) return false;
            t.id = db.insert(TABLE, null, valeurs(t));
            ajouterOperation(db, Operation.ACHAT, libelle, -t.prixMillimes);
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    /** Met à jour le trajet et règle la différence de prix (débit ou remboursement). */
    public boolean modifierEtRegler(Trajet t, String libelle) {
        Trajet ancien = parId(t.id);
        if (ancien == null) return false;
        int difference = t.prixMillimes - ancien.prixMillimes;
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (difference > 0 && soldeMillimes() < difference) return false;
            db.update(TABLE, valeurs(t), COL_ID + " = ? AND " + COL_USER + " = ?", argsIdUid(t.id));
            ajouterOperation(db, difference > 0 ? Operation.ACHAT : Operation.REMBOURSEMENT,
                    libelle, -difference);
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    /** Supprime la ligne choisie (par son identifiant) et rembourse son prix. */
    public void supprimerEtRembourser(Trajet t, String libelle) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            int lignes = db.delete(TABLE, COL_ID + " = ? AND " + COL_USER + " = ?", argsIdUid(t.id));
            if (lignes == 1) ajouterOperation(db, Operation.REMBOURSEMENT, libelle, t.prixMillimes);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private ContentValues valeurs(Trajet t) {
        ContentValues v = new ContentValues();
        v.put(COL_DEPART, t.depart);
        v.put(COL_ARRIVEE, t.arrivee);
        v.put(COL_ALLER_RETOUR, t.allerRetour ? 1 : 0);
        v.put(COL_DATE, t.dateIso);
        v.put(COL_HEURE, t.heure);
        v.put(COL_NB_GARES, t.nbGares);
        v.put(COL_PRIX, t.prixMillimes);
        v.put(COL_HABITUEL, t.habituel ? 1 : 0);
        v.put(COL_TELEPHONE, t.telephone == null ? "" : t.telephone);
        v.put(COL_USER, uid);
        return v;
    }

    // =====================================================================
    // Lecture des trajets de l’utilisateur connecté
    // =====================================================================

    public List<Trajet> tous() {
        return lire(COL_USER + " = ?", argsUid());
    }

    /** Trajets d’un mois donné, préfixe "2026-12". */
    public List<Trajet> duMois(String prefixeMois) {
        return lire(COL_USER + " = ? AND " + COL_DATE + " LIKE ?",
                new String[]{String.valueOf(uid), prefixeMois + "%"});
    }

    public Trajet parId(long id) {
        List<Trajet> liste = lire(COL_ID + " = ? AND " + COL_USER + " = ?", argsIdUid(id));
        return liste.isEmpty() ? null : liste.get(0);
    }

    /** Somme des prix en millimes (0 si aucun trajet). */
    public long totalMillimes() {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT COALESCE(SUM(" + COL_PRIX + "), 0) FROM " + TABLE
                        + " WHERE " + COL_USER + " = ?", argsUid())) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }

    private List<Trajet> lire(String selection, String[] args) {
        List<Trajet> liste = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(TABLE, null, selection, args, null, null, ORDRE)) {
            while (c.moveToNext()) {
                Trajet t = new Trajet();
                t.id = c.getLong(c.getColumnIndexOrThrow(COL_ID));
                t.depart = c.getString(c.getColumnIndexOrThrow(COL_DEPART));
                t.arrivee = c.getString(c.getColumnIndexOrThrow(COL_ARRIVEE));
                t.allerRetour = c.getInt(c.getColumnIndexOrThrow(COL_ALLER_RETOUR)) == 1;
                t.dateIso = c.getString(c.getColumnIndexOrThrow(COL_DATE));
                t.heure = c.getString(c.getColumnIndexOrThrow(COL_HEURE));
                t.nbGares = c.getInt(c.getColumnIndexOrThrow(COL_NB_GARES));
                t.prixMillimes = c.getInt(c.getColumnIndexOrThrow(COL_PRIX));
                t.habituel = c.getInt(c.getColumnIndexOrThrow(COL_HABITUEL)) == 1;
                t.telephone = c.getString(c.getColumnIndexOrThrow(COL_TELEPHONE));
                liste.add(t);
            }
        }
        return liste;
    }
}
