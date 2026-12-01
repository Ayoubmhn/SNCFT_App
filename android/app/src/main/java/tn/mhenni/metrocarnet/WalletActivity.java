package tn.mhenni.metrocarnet;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.List;

/** Écran 5 · Wallet : solde, recharges (rapides ou formulaire) et historique SQLite. */
public class WalletActivity extends AppCompatActivity {

    private TrajetDbHelper db;
    private OperationAdapter adapter;
    private TextView tvSolde, tvHistoriqueVide, tvErreurMoyen;
    private EditText etMontant;
    private Spinner spMoyen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Pas de session : retour à l’écran de connexion
        if (!Session.exiger(this)) return;
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_wallet);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets barres = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(barres.left, barres.top, barres.right, barres.bottom);
            return insets;
        });

        db = new TrajetDbHelper(this);

        // La carte et le formulaire défilent avec l’historique : en-tête de la ListView
        ListView lvOperations = findViewById(R.id.lv_operations);
        View entete = LayoutInflater.from(this).inflate(R.layout.wallet_entete, lvOperations, false);
        lvOperations.addHeaderView(entete, null, false);
        adapter = new OperationAdapter(this);
        lvOperations.setAdapter(adapter);

        tvSolde = entete.findViewById(R.id.tv_solde);
        tvHistoriqueVide = entete.findViewById(R.id.tv_historique_vide);
        tvErreurMoyen = entete.findViewById(R.id.tv_erreur_moyen);
        etMontant = entete.findViewById(R.id.et_montant);
        spMoyen = entete.findViewById(R.id.sp_moyen);

        // Recharges rapides : moyen par défaut D17
        entete.findViewById(R.id.btn_plus5).setOnClickListener(v -> recharger(5000, "D17"));
        entete.findViewById(R.id.btn_plus10).setOnClickListener(v -> recharger(10000, "D17"));
        entete.findViewById(R.id.btn_plus20).setOnClickListener(v -> recharger(20000, "D17"));

        // Recharge d’un autre montant : contrôle de la saisie
        entete.findViewById(R.id.btn_recharger).setOnClickListener(v -> {
            etMontant.setError(null);
            tvErreurMoyen.setVisibility(View.GONE);

            int montant = Tarif.parseMontant(etMontant.getText().toString());
            if (montant < 0) {
                etMontant.setError(getString(R.string.err_montant));
                etMontant.requestFocus();
                return;
            }
            if (spMoyen.getSelectedItemPosition() == 0) {
                tvErreurMoyen.setVisibility(View.VISIBLE);
                return;
            }
            recharger(montant, spMoyen.getSelectedItem().toString());
            etMontant.setText("");
            spMoyen.setSelection(0);
        });

        actualiser();
    }

    private void recharger(int montantMillimes, String moyen) {
        db.recharger(montantMillimes, getString(R.string.libelle_recharge, moyen));
        Toast.makeText(this, getString(R.string.recharge_ok, Tarif.formatDt(montantMillimes)),
                Toast.LENGTH_SHORT).show();
        actualiser();
    }

    /** Solde et historique relus depuis SQLite. */
    private void actualiser() {
        tvSolde.setText(Tarif.formatDt(db.soldeMillimes()));
        List<Operation> operations = db.operations();
        adapter.remplacer(operations);
        tvHistoriqueVide.setVisibility(operations.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
