package com.simats.diasrx.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.simats.diasrx.R;
import com.simats.diasrx.models.Medication;

import java.util.List;

public class MedicationAdapter extends RecyclerView.Adapter<MedicationAdapter.ViewHolder> {

    public interface OnDeleteListener {
        void onDelete(int position);
    }

    public interface OnEditListener {
        void onEdit(int position, Medication medication);
    }

    private final Context context;
    private final List<Medication> medicationList;
    private OnDeleteListener deleteListener;
    private OnEditListener editListener;

    public MedicationAdapter(Context context, List<Medication> medicationList) {
        this.context = context;
        this.medicationList = medicationList;
    }

    public void setOnDeleteListener(OnDeleteListener listener) {
        this.deleteListener = listener;
    }

    public void setOnEditListener(OnEditListener listener) {
        this.editListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_medication, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Medication med = medicationList.get(position);

        // Numbered index
        holder.tvMedIndex.setText(String.valueOf(position + 1));

        // Drug name + strength (real prescription format)
        String displayName = med.getName();
        if (med.getStrength() != null && !med.getStrength().isEmpty() && !med.getStrength().equals("N/A")) {
            displayName = med.getName() + " " + med.getStrength();
        }
        holder.tvDrugName.setText(displayName);

        // Qty badge
        holder.tvQty.setText("Qty: " + med.getQuantity());

        // Summary line: "OD • 3 Days"
        String duration = med.getDuration() != null ? med.getDuration() : "";
        holder.tvStrengthFreq.setText(med.getFrequency() + " • " + duration);

        // Instructions
        holder.tvInstructions.setText(med.getInstructions() != null ? med.getInstructions() : "");

        // Edit button
        holder.ivEdit.setOnClickListener(v -> {
            if (editListener != null) {
                editListener.onEdit(holder.getAdapterPosition(), med);
            }
        });

        // Delete button
        holder.ivDelete.setOnClickListener(v -> {
            if (deleteListener != null) {
                deleteListener.onDelete(holder.getAdapterPosition());
            }
        });
    }

    @Override
    public int getItemCount() {
        return medicationList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvMedIndex, tvDrugName, tvQty, tvStrengthFreq, tvInstructions;
        ImageView ivEdit, ivDelete;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMedIndex = itemView.findViewById(R.id.tvMedIndex);
            tvDrugName = itemView.findViewById(R.id.tvDrugName);
            tvQty = itemView.findViewById(R.id.tvQty);
            tvStrengthFreq = itemView.findViewById(R.id.tvStrengthFreq);
            tvInstructions = itemView.findViewById(R.id.tvInstructions);
            ivEdit = itemView.findViewById(R.id.ivEdit);
            ivDelete = itemView.findViewById(R.id.ivDelete);
        }
    }
}
