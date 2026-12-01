package tn.eps.metrocarnet;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Patterns;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/** Écran de lancement : connexion obligatoire avant d’accéder à l’application. */
public class LoginActivity extends AppCompatActivity {

    private EditText etEmail, etMdp;
    private TextView tvErreur;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Déjà connecté (session gardée) : directement à l’accueil
        if (Session.estConnecte(this)) {
            ouvrirAccueil();
            return;
        }

        EdgeToEdge.enable(this, SystemBarStyle.dark(Color.TRANSPARENT));
        setContentView(R.layout.activity_login);
        View header = findViewById(R.id.header);
        int paddingHaut = header.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            header.setPadding(header.getPaddingLeft(), paddingHaut + systemBars.top,
                    header.getPaddingRight(), header.getPaddingBottom());
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
            return insets;
        });

        etEmail = findViewById(R.id.et_email);
        etMdp = findViewById(R.id.et_mdp);
        tvErreur = findViewById(R.id.tv_erreur_login);
        CheckBox cbAfficher = findViewById(R.id.cb_afficher_mdp);

        cbAfficher.setOnCheckedChangeListener((b, afficher) -> afficherMotDePasse(etMdp, afficher));

        findViewById(R.id.btn_se_connecter).setOnClickListener(v -> connecter());
        // Touche « OK » du clavier = se connecter
        etMdp.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE) {
                connecter();
                return true;
            }
            return false;
        });

        findViewById(R.id.btn_creer_compte).setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, InscriptionActivity.class)));
    }

    private void connecter() {
        String email = etEmail.getText().toString();
        String mdp = etMdp.getText().toString();

        etEmail.setError(null);
        etMdp.setError(null);
        tvErreur.setVisibility(View.GONE);

        if (email.trim().isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            etEmail.setError(getString(R.string.err_email));
            etEmail.requestFocus();
            return;
        }
        if (mdp.isEmpty()) {
            etMdp.setError(getString(R.string.err_mdp_vide));
            etMdp.requestFocus();
            return;
        }

        String[] compte = new TrajetDbHelper(this).connecter(email, mdp);
        if (compte == null) {
            tvErreur.setVisibility(View.VISIBLE);
            etMdp.setText("");
            return;
        }
        Session.ouvrir(this, Long.parseLong(compte[0]), compte[1]);
        ouvrirAccueil();
    }

    private void ouvrirAccueil() {
        Intent accueil = new Intent(this, MainActivity.class);
        // L’écran de connexion ne reste pas dans la pile : « Retour » quitte l’application
        accueil.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(accueil);
        finish();
    }

    /** Partagé avec l’inscription : bascule entre texte masqué et visible. */
    static void afficherMotDePasse(EditText champ, boolean afficher) {
        int curseur = champ.getSelectionEnd();
        champ.setInputType(InputType.TYPE_CLASS_TEXT | (afficher
                ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                : InputType.TYPE_TEXT_VARIATION_PASSWORD));
        champ.setSelection(Math.max(0, curseur));
    }
}
