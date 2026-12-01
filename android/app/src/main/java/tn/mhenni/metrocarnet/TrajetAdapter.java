package tn.mhenni.metrocarnet;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

/** Adaptateur de la ListView : une carte par trajet avec Modifier / Supprimer. */
public class TrajetAdapter extends BaseAdapter {

    /** Actions déclenchées par les boutons d’une ligne. */
    public interface Actions {
        void modifier(Trajet trajet);
        void supprimer(Trajet trajet);
    }

    private final Context context;
    private final Actions actions;
    private final List<Trajet> trajets = new ArrayList<>();
    private final Drawable etoile;

    public TrajetAdapter(Context context, Actions actions) {
        this.context = context;
        this.actions = actions;
        int taille = Math.round(14 * context.getResources().getDisplayMetrics().density);
        etoile = ContextCompat.getDrawable(context, R.drawable.ic_star);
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
        h.tvPrix.setText(Tarif.formatDt(t.prixMillimes));
        h.tvDetails.setText(context.getString(R.string.item_details,
                Tarif.isoVersFr(t.dateIso), t.heure,
                context.getString(t.allerRetour ? R.string.rb_retour : R.string.rb_simple)));
        // Étoile après le texte pour un trajet habituel
        h.tvDetails.setCompoundDrawablesRelative(null, null, t.habituel ? etoile : null, null);

        h.btnModifier.setOnClickListener(v -> actions.modifier(t));
        h.btnSupprimer.setOnClickListener(v -> actions.supprimer(t));
        return convertView;
    }

    private static class ViewHolder {
        TextView tvTrajet, tvPrix, tvDetails;
        Button btnModifier, btnSupprimer;
    }
}
