package tn.mhenni.metrocarnet;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

/** Écran 4 · Carnet : liste des trajets enregistrés, modification et suppression. */
public class CarnetActivity extends AppCompatActivity implements TrajetAdapter.Actions {

    private TrajetDbHelper db;
    private TrajetAdapter adapter;
    private TextView tvTotalLabel, tvTotal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Pas de session : retour à l’écran de connexion
        if (!Session.exiger(this)) return;
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_carnet);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets barres = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int marge = getResources().getDimensionPixelSize(R.dimen.marge_ecran);
            v.setPadding(barres.left + marge, barres.top + marge,
                    barres.right + marge, barres.bottom + marge);
            return insets;
        });

        db = new TrajetDbHelper(this);
        tvTotalLabel = findViewById(R.id.tv_total_label);
        tvTotal = findViewById(R.id.tv_total);

        ListView lvTrajets = findViewById(R.id.lv_trajets);
        adapter = new TrajetAdapter(this, this);
        lvTrajets.setAdapter(adapter);
        // Liste vide : affichage automatique du message et du bouton d’ajout
        lvTrajets.setEmptyView(findViewById(R.id.vue_vide));

        findViewById(R.id.btn_ajouter).setOnClickListener(v ->
                startActivity(new Intent(CarnetActivity.this, TrajetActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        recharger();
    }

    /** La liste et le total sont toujours relus depuis SQLite. */
    private void recharger() {
        List<Trajet> trajets = db.tous();
        adapter.remplacer(trajets);
        tvTotalLabel.setText(getString(R.string.total_enregistre,
                getResources().getQuantityString(R.plurals.nb_trajets, trajets.size(), trajets.size())));
        tvTotal.setText(Tarif.formatDt(db.totalMillimes()));
    }

    @Override
    public void modifier(Trajet trajet) {
        Intent intent = new Intent(this, TrajetActivity.class);
        intent.putExtra(IntentKeys.ID, trajet.id);
        startActivity(intent);
    }

    @Override
    public void supprimer(Trajet trajet) {
        String message = getString(R.string.dialog_message,
                getString(R.string.trajet_fleche, trajet.depart, trajet.arrivee),
                Tarif.formatDt(trajet.prixMillimes), Tarif.isoVersFr(trajet.dateIso));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_titre)
                .setMessage(message)
                // Annuler : la liste reste intacte
                .setNegativeButton(R.string.dialog_annuler, null)
                // Supprimer : seule la ligne choisie est effacée, par son identifiant
                .setPositiveButton(R.string.dialog_supprimer, (d, which) -> {
                    db.supprimerEtRembourser(trajet, getString(R.string.libelle_remboursement,
                            trajet.depart, trajet.arrivee));
                    recharger();
                    Toast.makeText(this, getString(R.string.trajet_supprime,
                            Tarif.formatDt(trajet.prixMillimes)), Toast.LENGTH_SHORT).show();
                })
                .create();
        dialog.show();
        dialog.getButton(DialogInterface.BUTTON_POSITIVE)
                .setTextColor(ContextCompat.getColor(this, R.color.rouge));
    }
}
