package tn.eps.metrocarnet;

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
import android.content.Context;
import android.content.res.ColorStateList;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import java.util.ArrayList;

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
            Insets systemBars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = new TrajetDbHelper(this);

        // La carte et le formulaire défilent avec l’historique : en-tête de la ListView
        ListView lvOperations = findViewById(R.id.lv_operations);
        View entete = LayoutInflater.from(this).inflate(R.layout.entete_wallet, lvOperations, false);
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

            int montant = Calcul.parseMontant(etMontant.getText().toString());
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
        Toast.makeText(this, getString(R.string.recharge_ok, Calcul.formatDt(montantMillimes)),
                Toast.LENGTH_SHORT).show();
        actualiser();
    }

    /** Solde et historique relus depuis SQLite. */
    private void actualiser() {
        tvSolde.setText(Calcul.formatDt(db.soldeMillimes()));
        List<Operation> operations = db.operations();
        adapter.remplacer(operations);
        tvHistoriqueVide.setVisibility(operations.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // ---------- Adaptateur de la ListView ----------

    /** Adaptateur de l’historique du wallet. */
    static class OperationAdapter extends BaseAdapter {

        private final Context context;
        private final List<Operation> operations = new ArrayList<>();

        OperationAdapter(Context context) {
            this.context = context;
        }

        public void remplacer(List<Operation> nouvelles) {
            operations.clear();
            operations.addAll(nouvelles);
            notifyDataSetChanged();
        }

        @Override public int getCount() { return operations.size(); }
        @Override public Operation getItem(int position) { return operations.get(position); }
        @Override public long getItemId(int position) { return operations.get(position).id; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(context).inflate(R.layout.item_operation, parent, false);
            }
            ImageView ivOp = convertView.findViewById(R.id.iv_op);
            TextView tvLibelle = convertView.findViewById(R.id.tv_op_libelle);
            TextView tvDate = convertView.findViewById(R.id.tv_op_date);
            TextView tvMontant = convertView.findViewById(R.id.tv_op_montant);

            Operation o = getItem(position);
            tvLibelle.setText(o.libelle);
            tvDate.setText(context.getString(R.string.date_heure, Calcul.isoVersFr(o.dateIso), o.heure));

            boolean credit = o.montantMillimes > 0;
            int couleur = ContextCompat.getColor(context, credit ? R.color.vert_texte : R.color.rouge);
            tvMontant.setText((credit ? "+" : "−") + Calcul.formatDt(Math.abs(o.montantMillimes)));
            tvMontant.setTextColor(couleur);

            int icone;
            if (Operation.RECHARGE.equals(o.type)) icone = R.drawable.ic_ajouter;
            else if (Operation.REMBOURSEMENT.equals(o.type)) icone = R.drawable.ic_annuler;
            else icone = R.drawable.ic_train;
            ivOp.setImageResource(icone);
            ivOp.setBackgroundResource(credit ? R.drawable.bg_rond_vert : R.drawable.bg_rond_rouge);
            ImageViewCompat.setImageTintList(ivOp, ColorStateList.valueOf(couleur));
            return convertView;
        }
    }
}
