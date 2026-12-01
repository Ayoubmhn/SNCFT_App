package tn.mhenni.metrocarnet;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import java.util.ArrayList;
import java.util.List;

/** Adaptateur de l’historique du wallet. */
public class OperationAdapter extends BaseAdapter {

    private final Context context;
    private final List<Operation> operations = new ArrayList<>();

    public OperationAdapter(Context context) {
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
        tvDate.setText(context.getString(R.string.date_heure, Tarif.isoVersFr(o.dateIso), o.heure));

        boolean credit = o.montantMillimes > 0;
        int couleur = ContextCompat.getColor(context, credit ? R.color.vert_texte : R.color.rouge);
        tvMontant.setText((credit ? "+" : "−") + Tarif.formatDt(Math.abs(o.montantMillimes)));
        tvMontant.setTextColor(couleur);

        int icone;
        if (Operation.RECHARGE.equals(o.type)) icone = R.drawable.ic_add;
        else if (Operation.REMBOURSEMENT.equals(o.type)) icone = R.drawable.ic_undo;
        else icone = R.drawable.ic_tram;
        ivOp.setImageResource(icone);
        ivOp.setBackgroundResource(credit ? R.drawable.bg_rond_vert : R.drawable.bg_rond_rouge);
        ImageViewCompat.setImageTintList(ivOp, ColorStateList.valueOf(couleur));
        return convertView;
    }
}
