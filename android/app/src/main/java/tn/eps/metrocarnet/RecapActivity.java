package tn.eps.metrocarnet;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/** Écran 3 · Récapitulatif : calcul du prix, enregistrement SQLite et actions externes. */
public class RecapActivity extends AppCompatActivity {

    private Trajet trajet;
    private TrajetDbHelper db;
    private TextView tvSoldeInfo;
    private Button btnEnregistrer;
    private int aDebiter;   // millimes à prélever (négatif = remboursement)

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Pas de session : retour à l’écran de connexion
        if (!Session.exiger(this)) return;
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_recap);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Réception des extras envoyés par TrajetActivity
        Intent recu = getIntent();
        trajet = new Trajet();
        trajet.id = recu.getLongExtra(IntentKeys.EXTRA_ID, 0);
        trajet.depart = texte(recu.getStringExtra(IntentKeys.EXTRA_DEPART));
        trajet.arrivee = texte(recu.getStringExtra(IntentKeys.EXTRA_ARRIVEE));
        trajet.nbGares = recu.getIntExtra(IntentKeys.EXTRA_NB_GARES, 0);
        trajet.allerRetour = recu.getBooleanExtra(IntentKeys.EXTRA_ALLER_RETOUR, false);
        trajet.dateIso = texte(recu.getStringExtra(IntentKeys.EXTRA_DATE));
        trajet.heure = texte(recu.getStringExtra(IntentKeys.EXTRA_HEURE));
        trajet.telephone = texte(recu.getStringExtra(IntentKeys.EXTRA_TELEPHONE));
        trajet.habituel = recu.getBooleanExtra(IntentKeys.EXTRA_HABITUEL, false);
        trajet.prixMillimes = Calcul.prixTotal(trajet.nbGares, trajet.allerRetour);

        if (trajet.nbGares <= 0 || trajet.dateIso.isEmpty()) {
            finish(); // ouverture sans données valides
            return;
        }
        afficher();

        db = new TrajetDbHelper(this);
        tvSoldeInfo = findViewById(R.id.tv_solde_info);
        btnEnregistrer = findViewById(R.id.btn_enregistrer);

        // Modification : seule la différence avec l’ancien prix est débitée ou remboursée
        aDebiter = trajet.prixMillimes;
        if (trajet.id > 0) {
            Trajet ancien = db.parId(trajet.id);
            if (ancien != null) aDebiter = trajet.prixMillimes - ancien.prixMillimes;
        }

        btnEnregistrer.setOnClickListener(v -> {
            if (soldeSuffisant()) {
                enregistrer();
            } else {
                // Solde insuffisant : recharger puis revenir ici (onResume recalcule)
                startActivity(new Intent(RecapActivity.this, WalletActivity.class));
            }
        });

        // Retour au formulaire resté ouvert, avec la saisie intacte
        findViewById(R.id.btn_modifier).setOnClickListener(v -> finish());

        // Intent implicite : gare d’arrivée dans une application de cartes
        findViewById(R.id.btn_gare).setOnClickListener(v -> {
            String recherche = getString(R.string.recherche_gare, trajet.arrivee);
            Intent carte = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("geo:0,0?q=" + Uri.encode(recherche)));
            ouvrirExterne(carte);
        });

        // Intent implicite : SMS préparé (l’utilisateur décide de l’envoyer)
        findViewById(R.id.btn_prevenir).setOnClickListener(v -> {
            if (trajet.telephone.isEmpty()) {
                Toast.makeText(this, R.string.prevenir_inactif, Toast.LENGTH_LONG).show();
                return;
            }
            String arrivee = Calcul.ajouterMinutes(trajet.heure, Calcul.dureeMinutes(trajet.nbGares));
            Intent sms = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + trajet.telephone));
            sms.putExtra("sms_body", getString(R.string.sms_texte,
                    trajet.depart, trajet.arrivee, trajet.heure, arrivee));
            ouvrirExterne(sms);
        });

        // Intent implicite : partage texte avec sélecteur d’applications
        findViewById(R.id.btn_partager).setOnClickListener(v -> {
            Intent partage = new Intent(Intent.ACTION_SEND);
            partage.setType("text/plain");
            partage.putExtra(Intent.EXTRA_TEXT, getString(R.string.partage_texte,
                    trajet.depart, trajet.arrivee, Calcul.isoVersFr(trajet.dateIso), trajet.heure,
                    libelleType().toLowerCase(java.util.Locale.FRENCH), Calcul.formatDt(trajet.prixMillimes)));
            ouvrirExterne(Intent.createChooser(partage, getString(R.string.choisir_application)));
        });
    }

    private void afficher() {
        int unitaire = Calcul.prixUnitaire(trajet.nbGares);

        ((TextView) findViewById(R.id.tv_trajet)).setText(
                getString(R.string.trajet_fleche, trajet.depart, trajet.arrivee));
        ((TextView) findViewById(R.id.tv_pill_type)).setText(libelleType());
        findViewById(R.id.tv_pill_habituel).setVisibility(trajet.habituel ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.tv_date_heure)).setText(
                getString(R.string.date_heure, Calcul.isoVersFr(trajet.dateIso), trajet.heure));
        ((TextView) findViewById(R.id.tv_gares)).setText(String.valueOf(trajet.nbGares));
        ((TextView) findViewById(R.id.tv_tarif)).setText(trajet.allerRetour
                ? getString(R.string.tarif_fois_deux, Calcul.formatDt(unitaire))
                : Calcul.formatDt(unitaire));
        ((TextView) findViewById(R.id.tv_duree)).setText(
                getString(R.string.duree_min, Calcul.dureeMinutes(trajet.nbGares)));
        ((TextView) findViewById(R.id.tv_co2)).setText(
                getString(R.string.co2_kg, Calcul.formatKg(trajet.co2Kg())));
        ((TextView) findViewById(R.id.tv_total)).setText(Calcul.formatDt(trajet.prixMillimes));
    }

    /** Recalculé à chaque retour (par exemple après une recharge du wallet). */
    @Override
    protected void onResume() {
        super.onResume();
        if (db != null) majPaiement();
    }

    private boolean soldeSuffisant() {
        return aDebiter <= 0 || db.soldeMillimes() >= aDebiter;
    }

    private void majPaiement() {
        long solde = db.soldeMillimes();
        if (!soldeSuffisant()) {
            tvSoldeInfo.setText(getString(R.string.solde_insuffisant,
                    Calcul.formatDt(solde), Calcul.formatDt(aDebiter - solde)));
            tvSoldeInfo.setTextColor(ContextCompat.getColor(this, R.color.rouge));
            btnEnregistrer.setText(R.string.btn_recharger_wallet);
            return;
        }
        tvSoldeInfo.setTextColor(ContextCompat.getColor(this, R.color.secondaire));
        tvSoldeInfo.setText(getString(aDebiter >= 0 ? R.string.solde_apres : R.string.solde_rembourse,
                Calcul.formatDt(solde), Calcul.formatDt(solde - aDebiter)));
        if (trajet.id > 0) {
            btnEnregistrer.setText(R.string.btn_mettre_a_jour);
        } else {
            btnEnregistrer.setText(getString(R.string.btn_payer, Calcul.formatDt(aDebiter)));
        }
    }

    private void enregistrer() {
        boolean ok;
        if (trajet.id > 0) {
            ok = db.modifierEtRegler(trajet,
                    getString(R.string.libelle_modif, trajet.depart, trajet.arrivee));
            if (ok) Toast.makeText(this, R.string.trajet_mis_a_jour, Toast.LENGTH_SHORT).show();
        } else {
            ok = db.payerEtAjouter(trajet,
                    getString(R.string.libelle_achat, trajet.depart, trajet.arrivee));
            if (ok) Toast.makeText(this, getString(R.string.paiement_ok,
                    Calcul.formatDt(trajet.prixMillimes)), Toast.LENGTH_SHORT).show();
        }
        if (!ok) {          // solde modifié entre-temps
            majPaiement();
            return;
        }
        // Revenir à l’accueil en fermant formulaire et récapitulatif, puis ouvrir la liste actualisée
        Intent accueil = new Intent(this, MainActivity.class);
        accueil.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        accueil.putExtra(IntentKeys.EXTRA_OUVRIR_CARNET, true);
        startActivity(accueil);
    }

    private String libelleType() {
        return getString(trajet.allerRetour ? R.string.rb_retour : R.string.rb_simple);
    }

    private static String texte(String valeur) {
        return valeur == null ? "" : valeur;
    }

    /** Intent implicite : on vérifie qu’une application peut répondre avant de l’ouvrir. */
    private void ouvrirExterne(Intent intent) {
        if (intent.resolveActivity(getPackageManager()) != null) {
            startActivity(intent);
        } else {
            Toast.makeText(this, R.string.aucune_application, Toast.LENGTH_LONG).show();
        }
    }
}
