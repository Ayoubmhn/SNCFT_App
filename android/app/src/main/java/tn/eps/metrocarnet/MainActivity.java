package tn.eps.metrocarnet;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Écran 1 · Accueil : statistiques du mois et menu. */
public class MainActivity extends AppCompatActivity {

    private TrajetDbHelper db;
    private TextView tvLabelMois, tvTotalMois, tvNbTrajets, tvCo2, tvHeures, tvConseil;
    private ProgressBar pbConseil;
    private Button btnWallet;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Pas de session : retour à l’écran de connexion
        if (!Session.exiger(this)) return;
        // En-tête navy : icônes claires dans la barre d’état
        EdgeToEdge.enable(this, SystemBarStyle.dark(Color.TRANSPARENT));
        setContentView(R.layout.activity_main);

        View header = findViewById(R.id.header);
        int paddingHautHeader = header.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            // La couleur de l’en-tête passe sous la barre d’état
            header.setPadding(header.getPaddingLeft(), paddingHautHeader + systemBars.top,
                    header.getPaddingRight(), header.getPaddingBottom());
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = new TrajetDbHelper(this);

        tvLabelMois = findViewById(R.id.tv_label_mois);
        tvTotalMois = findViewById(R.id.tv_total_mois);
        tvNbTrajets = findViewById(R.id.tv_nb_trajets);
        tvCo2 = findViewById(R.id.tv_co2);
        tvHeures = findViewById(R.id.tv_heures);
        tvConseil = findViewById(R.id.tv_conseil_texte);
        pbConseil = findViewById(R.id.pb_conseil);

        Button btnNouveau = findViewById(R.id.btn_nouveau);
        Button btnCarnet = findViewById(R.id.btn_carnet);
        Button btnHoraires = findViewById(R.id.btn_horaires);

        // Utilisateur connecté et déconnexion
        ((TextView) findViewById(R.id.tv_sous_titre))
                .setText(getString(R.string.bonjour, Session.nom(this)));
        findViewById(R.id.btn_deconnexion).setOnClickListener(v -> demanderDeconnexion());
        btnWallet = findViewById(R.id.btn_wallet);
        btnWallet.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, WalletActivity.class)));

        // Intent explicites
        btnNouveau.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, TrajetActivity.class)));
        btnCarnet.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, CarnetActivity.class)));

        // Intent implicite : site officiel dans le navigateur
        btnHoraires.setOnClickListener(v -> {
            Intent web = new Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.url_sncft)));
            ouvrirExterne(web);
        });

        traiterOuvertureCarnet(getIntent());
    }

    /** Après un enregistrement, RecapActivity revient ici (CLEAR_TOP) puis ouvre la liste. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        traiterOuvertureCarnet(intent);
    }

    private void traiterOuvertureCarnet(Intent intent) {
        if (intent != null && intent.getBooleanExtra(IntentKeys.EXTRA_OUVRIR_CARNET, false)) {
            intent.removeExtra(IntentKeys.EXTRA_OUVRIR_CARNET);
            startActivity(new Intent(this, CarnetActivity.class));
        }
    }

    /** Relu à chaque retour sur l’accueil pour refléter la base. */
    @Override
    protected void onResume() {
        super.onResume();
        afficherStatistiques();
    }

    private void afficherStatistiques() {
        Date maintenant = new Date();
        String prefixe = new SimpleDateFormat("yyyy-MM", Locale.ROOT).format(maintenant);
        String mois = new SimpleDateFormat("MMMM", Locale.FRENCH).format(maintenant);

        List<Trajet> trajets = db.duMois(prefixe);
        long totalMillimes = 0;
        int nbTrajets = 0;
        int minutes = 0;
        double co2 = 0;
        for (Trajet t : trajets) {
            totalMillimes += t.prixMillimes;
            nbTrajets += Calcul.nbTrajets(t.allerRetour);
            minutes += t.dureeTotaleMinutes();
            co2 += t.co2Kg();
        }

        tvLabelMois.setText(getString(R.string.depense_mois, mois));
        tvTotalMois.setText(Calcul.formatDt(totalMillimes));
        tvNbTrajets.setText(String.valueOf(nbTrajets));
        tvCo2.setText(Calcul.formatKg(co2));
        tvHeures.setText(Calcul.formatHeures(minutes));
        btnWallet.setText(getString(R.string.btn_wallet_solde, Calcul.formatDt(db.soldeMillimes())));

        int abonnement = Calcul.ABONNEMENT_ETUDIANT_MILLIMES;
        pbConseil.setProgress((int) Math.min(100, totalMillimes * 100 / abonnement));
        if (totalMillimes < abonnement) {
            tvConseil.setText(getString(R.string.conseil_reste,
                    Calcul.formatDt(abonnement), Calcul.formatDt(abonnement - totalMillimes)));
        } else {
            tvConseil.setText(getString(R.string.conseil_atteint,
                    Calcul.formatDt(totalMillimes), Calcul.formatDt(abonnement)));
        }
    }

    private void demanderDeconnexion() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_deconnexion_titre)
                .setMessage(R.string.dialog_deconnexion_message)
                .setNegativeButton(R.string.dialog_annuler, null)
                .setPositiveButton(R.string.btn_deconnexion, (d, w) -> {
                    Session.fermer(this);
                    Intent login = new Intent(this, LoginActivity.class);
                    // Vide la pile : « Retour » ne peut plus revenir dans l’application
                    login.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(login);
                    finish();
                })
                .show();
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
