package tn.eps.metrocarnet;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.constraintlayout.widget.Group;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Calendar;
import java.util.Locale;

/** Écran 2 · Formulaire : ajout d’un trajet, ou modification si un ID est reçu. */
public class TrajetActivity extends AppCompatActivity {

    private static final String ETAT_DATE = "date";
    private static final String ETAT_HEURE = "heure";

    private Spinner spDepart, spArrivee;
    private RadioGroup rgType;
    private EditText etDate, etHeure, etTelephone;
    private SwitchCompat swPrevenir;
    private Group grpTelephone;
    private CheckBox cbHabituel;
    private TextView tvErreurGares, tvErreurType;

    private long idTrajet = 0;      // 0 = nouveau trajet
    private String dateIso;         // "2026-11-30"
    private String heure;           // "07:40"

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Pas de session : retour à l’écran de connexion
        if (!Session.exiger(this)) return;
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_trajet);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        TextView tvTitre = findViewById(R.id.tv_titre);
        spDepart = findViewById(R.id.sp_depart);
        spArrivee = findViewById(R.id.sp_arrivee);
        rgType = findViewById(R.id.rg_type);
        etDate = findViewById(R.id.et_date);
        etHeure = findViewById(R.id.et_heure);
        swPrevenir = findViewById(R.id.sw_prevenir);
        grpTelephone = findViewById(R.id.grp_telephone);
        etTelephone = findViewById(R.id.et_telephone);
        cbHabituel = findViewById(R.id.cb_habituel);
        tvErreurGares = findViewById(R.id.tv_erreur_gares);
        tvErreurType = findViewById(R.id.tv_erreur_type);
        Button btnReset = findViewById(R.id.btn_reset);
        Button btnRecap = findViewById(R.id.btn_recap);

        // Valeurs par défaut : aujourd’hui, heure actuelle
        initialiserDateHeure();

        // Mode modification : préremplir à partir de la base
        idTrajet = getIntent().getLongExtra(IntentKeys.EXTRA_ID, 0);
        if (idTrajet > 0) {
            tvTitre.setText(R.string.titre_modifier);
            Trajet t = new TrajetDbHelper(this).parId(idTrajet);
            if (t == null) {
                Toast.makeText(this, R.string.trajet_introuvable, Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            preremplir(t);
        }

        // Restaurer date et heure après une rotation (les vues restaurent leur propre état)
        if (savedInstanceState != null) {
            dateIso = savedInstanceState.getString(ETAT_DATE, dateIso);
            heure = savedInstanceState.getString(ETAT_HEURE, heure);
        }
        afficherDateHeure();

        etDate.setOnClickListener(v -> choisirDate());
        etHeure.setOnClickListener(v -> choisirHeure());

        swPrevenir.setOnCheckedChangeListener((bouton, actif) -> {
            grpTelephone.setVisibility(actif ? View.VISIBLE : View.GONE);
            if (!actif) etTelephone.setError(null);
        });
        grpTelephone.setVisibility(swPrevenir.isChecked() ? View.VISIBLE : View.GONE);

        rgType.setOnCheckedChangeListener((groupe, id) -> tvErreurType.setVisibility(View.GONE));

        btnReset.setOnClickListener(v -> reinitialiser());
        btnRecap.setOnClickListener(v -> ouvrirRecap());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(ETAT_DATE, dateIso);
        outState.putString(ETAT_HEURE, heure);
    }

    // ---------- Validation puis Intent explicite vers le récapitulatif ----------

    private void ouvrirRecap() {
        // Les valeurs sont lues au moment du clic
        int posDepart = spDepart.getSelectedItemPosition();
        int posArrivee = spArrivee.getSelectedItemPosition();
        int idType = rgType.getCheckedRadioButtonId();
        boolean prevenir = swPrevenir.isChecked();
        String telephone = etTelephone.getText().toString().trim();

        tvErreurGares.setVisibility(View.GONE);
        tvErreurType.setVisibility(View.GONE);
        etTelephone.setError(null);

        // 1. Gares : la position 0 (« Choisir une gare ») est refusée
        if (posDepart == 0) {
            afficherErreurGares(R.string.err_depart);
            return;
        }
        if (posArrivee == 0) {
            afficherErreurGares(R.string.err_arrivee);
            return;
        }
        if (posDepart == posArrivee) {
            afficherErreurGares(R.string.err_meme_gare);
            return;
        }
        // 2. Type de billet : -1 = aucun bouton coché
        if (idType == -1) {
            tvErreurType.setVisibility(View.VISIBLE);
            return;
        }
        // 3. Téléphone obligatoire seulement si le Switch est activé
        if (prevenir && !Calcul.telephoneValide(telephone)) {
            etTelephone.setError(getString(R.string.err_telephone));
            etTelephone.requestFocus();
            return;
        }

        Intent intent = new Intent(TrajetActivity.this, RecapActivity.class);
        intent.putExtra(IntentKeys.EXTRA_ID, idTrajet);
        intent.putExtra(IntentKeys.EXTRA_DEPART, spDepart.getSelectedItem().toString());
        intent.putExtra(IntentKeys.EXTRA_ARRIVEE, spArrivee.getSelectedItem().toString());
        intent.putExtra(IntentKeys.EXTRA_NB_GARES, Calcul.nbGares(posDepart, posArrivee));
        intent.putExtra(IntentKeys.EXTRA_ALLER_RETOUR, idType == R.id.rb_retour);
        intent.putExtra(IntentKeys.EXTRA_DATE, dateIso);
        intent.putExtra(IntentKeys.EXTRA_HEURE, heure);
        intent.putExtra(IntentKeys.EXTRA_TELEPHONE, prevenir ? telephone.replace(" ", "") : "");
        intent.putExtra(IntentKeys.EXTRA_HABITUEL, cbHabituel.isChecked());
        startActivity(intent);
        // Le formulaire reste ouvert : « Modifier » dans le récapitulatif y revient par finish()
    }

    private void afficherErreurGares(int message) {
        tvErreurGares.setText(message);
        tvErreurGares.setVisibility(View.VISIBLE);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void reinitialiser() {
        spDepart.setSelection(0);
        spArrivee.setSelection(0);
        rgType.clearCheck();
        initialiserDateHeure();
        afficherDateHeure();
        swPrevenir.setChecked(false);
        etTelephone.setText("");
        etTelephone.setError(null);
        cbHabituel.setChecked(false);
        tvErreurGares.setVisibility(View.GONE);
        tvErreurType.setVisibility(View.GONE);
    }

    // ---------- Préremplissage (modification) ----------

    private void preremplir(Trajet t) {
        spDepart.setSelection(positionGare(t.depart));
        spArrivee.setSelection(positionGare(t.arrivee));
        rgType.check(t.allerRetour ? R.id.rb_retour : R.id.rb_simple);
        dateIso = t.dateIso;
        heure = t.heure;
        boolean prevenir = t.telephone != null && !t.telephone.isEmpty();
        swPrevenir.setChecked(prevenir);
        etTelephone.setText(prevenir ? t.telephone : "");
        cbHabituel.setChecked(t.habituel);
    }

    private int positionGare(String nom) {
        String[] gares = getResources().getStringArray(R.array.gares);
        for (int i = 1; i < gares.length; i++) {
            if (gares[i].equals(nom)) return i;
        }
        return 0;
    }

    // ---------- Date et heure ----------

    private void initialiserDateHeure() {
        Calendar c = Calendar.getInstance();
        dateIso = String.format(Locale.ROOT, "%04d-%02d-%02d",
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
        heure = String.format(Locale.ROOT, "%02d:%02d",
                c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
    }

    private void afficherDateHeure() {
        etDate.setText(Calcul.isoVersFr(dateIso));
        etHeure.setText(heure);
    }

    private void choisirDate() {
        String[] p = dateIso.split("-");
        new DatePickerDialog(this, (picker, annee, mois, jour) -> {
            dateIso = String.format(Locale.ROOT, "%04d-%02d-%02d", annee, mois + 1, jour);
            afficherDateHeure();
        }, Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2])).show();
    }

    private void choisirHeure() {
        String[] p = heure.split(":");
        new TimePickerDialog(this, (picker, h, m) -> {
            heure = String.format(Locale.ROOT, "%02d:%02d", h, m);
            afficherDateHeure();
        }, Integer.parseInt(p[0]), Integer.parseInt(p[1]), true).show();
    }
}
