package tn.eps.metrocarnet;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/** Création d’un compte : contrôle de chaque champ puis insertion dans « utilisateurs ». */
public class InscriptionActivity extends AppCompatActivity {

    private EditText etNom, etEmail, etMdp, etMdp2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_inscription);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etNom = findViewById(R.id.et_nom);
        etEmail = findViewById(R.id.et_email);
        etMdp = findViewById(R.id.et_mdp);
        etMdp2 = findViewById(R.id.et_mdp2);
        CheckBox cbAfficher = findViewById(R.id.cb_afficher_mdp);

        cbAfficher.setOnCheckedChangeListener((b, afficher) -> {
            LoginActivity.afficherMotDePasse(etMdp, afficher);
            LoginActivity.afficherMotDePasse(etMdp2, afficher);
        });

        findViewById(R.id.btn_inscrire).setOnClickListener(v -> inscrire());
        // Retour à l’écran de connexion resté en dessous
        findViewById(R.id.btn_deja_compte).setOnClickListener(v -> finish());
    }

    private void inscrire() {
        String nom = etNom.getText().toString().trim();
        String email = etEmail.getText().toString();
        String mdp = etMdp.getText().toString();
        String mdp2 = etMdp2.getText().toString();

        etNom.setError(null);
        etEmail.setError(null);
        etMdp.setError(null);
        etMdp2.setError(null);

        if (nom.length() < 2) {
            refuser(etNom, R.string.err_nom);
            return;
        }
        if (email.trim().isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            refuser(etEmail, R.string.err_email);
            return;
        }
        if (!Securite.motDePasseValide(mdp)) {
            refuser(etMdp, R.string.err_mdp_regle);
            return;
        }
        if (!mdp.equals(mdp2)) {
            refuser(etMdp2, R.string.err_mdp_confirmation);
            return;
        }

        TrajetDbHelper db = new TrajetDbHelper(this);
        if (db.emailExiste(email)) {
            refuser(etEmail, R.string.err_email_pris);
            return;
        }
        long id = db.inscrire(nom, email, mdp);
        if (id <= 0) {                     // contrainte UNIQUE (double clic, par exemple)
            refuser(etEmail, R.string.err_email_pris);
            return;
        }

        // Compte créé : connexion directe, retour impossible vers les formulaires
        Session.ouvrir(this, id, nom);
        Toast.makeText(this, getString(R.string.bienvenue, nom), Toast.LENGTH_SHORT).show();
        Intent accueil = new Intent(this, MainActivity.class);
        accueil.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(accueil);
        finish();
    }

    private void refuser(EditText champ, int message) {
        champ.setError(getString(message));
        champ.requestFocus();
    }
}
