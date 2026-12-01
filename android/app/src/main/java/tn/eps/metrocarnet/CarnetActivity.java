package tn.eps.metrocarnet;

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

import java.util.List;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import java.util.ArrayList;

/** Écran 4 · Carnet : liste des trajets enregistrés, modification et suppression. */
public class CarnetActivity extends AppCompatActivity {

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
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int marge = getResources().getDimensionPixelSize(R.dimen.marge_ecran);
            v.setPadding(systemBars.left + marge, systemBars.top + marge,
                    systemBars.right + marge, systemBars.bottom + marge);
            return insets;
        });

        db = new TrajetDbHelper(this);
        tvTotalLabel = findViewById(R.id.tv_total_label);
        tvTotal = findViewById(R.id.tv_total);

        ListView lvTrajets = findViewById(R.id.lv_trajets);
        adapter = new TrajetAdapter(this);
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
        tvTotal.setText(Calcul.formatDt(db.totalMillimes()));
    }

    /** Bouton « Modifier » d’une ligne : formulaire prérempli. */
    void modifier(Trajet trajet) {
        Intent intent = new Intent(this, TrajetActivity.class);
        intent.putExtra(IntentKeys.EXTRA_ID, trajet.id);
        startActivity(intent);
    }

    /** Bouton « Supprimer » d’une ligne : confirmation puis suppression. */
    void supprimer(Trajet trajet) {
        String message = getString(R.string.dialog_message,
                getString(R.string.trajet_fleche, trajet.depart, trajet.arrivee),
                Calcul.formatDt(trajet.prixMillimes), Calcul.isoVersFr(trajet.dateIso));

        AlertDialog dialog = new AlertDialog.Builder(this)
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
                            Calcul.formatDt(trajet.prixMillimes)), Toast.LENGTH_SHORT).show();
                })
                .create();
        dialog.show();
        dialog.getButton(DialogInterface.BUTTON_POSITIVE)
                .setTextColor(ContextCompat.getColor(this, R.color.rouge));
    }

    // ---------- Adaptateur de la ListView ----------

    /** Adaptateur de la ListView : une carte par trajet avec Modifier / Supprimer. */
    static class TrajetAdapter extends BaseAdapter {

        private final CarnetActivity activite;
        private final Context context;
        private final List<Trajet> trajets = new ArrayList<>();
        private final Drawable etoile;

        TrajetAdapter(CarnetActivity activite) {
            this.activite = activite;
            this.context = activite;
            int taille = Math.round(14 * context.getResources().getDisplayMetrics().density);
            etoile = ContextCompat.getDrawable(context, R.drawable.ic_etoile);
            if (etoile != null) etoile.setBounds(0, 0, taille, taille);
        }

        public void remplacer(List<Trajet> nouveaux) {
            trajets.clear();
            trajets.addAll(nouveaux);
            notifyDataSetChanged();
        }

        @Override public int getCount() { return trajets.size(); }
        @Override public Trajet getItem(int position) { return trajets.get(position); }
        @Override public long getItemId(int position) { return trajets.get(position).id; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ViewHolder h;
            if (convertView == null) {
                convertView = LayoutInflater.from(context).inflate(R.layout.item_trajet, parent, false);
                h = new ViewHolder();
                h.tvTrajet = convertView.findViewById(R.id.tv_item_trajet);
                h.tvPrix = convertView.findViewById(R.id.tv_item_prix);
                h.tvDetails = convertView.findViewById(R.id.tv_item_details);
                h.btnModifier = convertView.findViewById(R.id.btn_item_modifier);
                h.btnSupprimer = convertView.findViewById(R.id.btn_item_supprimer);
                convertView.setTag(h);
            } else {
                h = (ViewHolder) convertView.getTag();
            }

            Trajet t = getItem(position);
            h.tvTrajet.setText(context.getString(R.string.trajet_fleche, t.depart, t.arrivee));
            h.tvPrix.setText(Calcul.formatDt(t.prixMillimes));
            h.tvDetails.setText(context.getString(R.string.item_details,
                    Calcul.isoVersFr(t.dateIso), t.heure,
                    context.getString(t.allerRetour ? R.string.rb_retour : R.string.rb_simple)));
            // Étoile après le texte pour un trajet habituel
            h.tvDetails.setCompoundDrawablesRelative(null, null, t.habituel ? etoile : null, null);

            h.btnModifier.setOnClickListener(v -> activite.modifier(t));
            h.btnSupprimer.setOnClickListener(v -> activite.supprimer(t));
            return convertView;
        }

        private static class ViewHolder {
            TextView tvTrajet, tvPrix, tvDetails;
            Button btnModifier, btnSupprimer;
        }
    }
}
