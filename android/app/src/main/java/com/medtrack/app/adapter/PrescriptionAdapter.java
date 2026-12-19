package com.medtrack.app.adapter;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.medtrack.app.R;
import com.medtrack.app.model.Prescription;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class PrescriptionAdapter extends RecyclerView.Adapter<PrescriptionAdapter.PrescriptionViewHolder> {

    private List<Prescription> prescriptions;
    private OnPrescriptionFileClickListener fileClickListener;

    public interface OnPrescriptionFileClickListener {
        void onViewFileClick(Prescription prescription);
    }

    public PrescriptionAdapter(List<Prescription> prescriptions, OnPrescriptionFileClickListener fileClickListener) {
        this.prescriptions = prescriptions;
        this.fileClickListener = fileClickListener;
    }

    public void updateList(List<Prescription> newPrescriptions) {
        this.prescriptions = newPrescriptions;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PrescriptionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_prescription, parent, false);
        return new PrescriptionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PrescriptionViewHolder holder, int position) {
        Prescription prescription = prescriptions.get(position);
        
        holder.tvMedicineName.setText(prescription.getMedicineName());
        holder.tvDosage.setText(prescription.getDosage() != null ? prescription.getDosage() : "N/A");
        holder.tvInstructions.setText(prescription.getInstructions() != null ? prescription.getInstructions() : "No special instructions");
        
        holder.tvStartDate.setText("Start: " + prescription.getStartDate());

        try {
            LocalDate start = LocalDate.parse(prescription.getStartDate());
            LocalDate end = start.plusDays(prescription.getDurationDays());
            LocalDate today = LocalDate.now();
            
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            holder.tvEndDate.setText("Ends: " + end.format(formatter) + " (" + prescription.getDurationDays() + " Days)");

            long daysLeft = ChronoUnit.DAYS.between(today, end);

            if (daysLeft < 0) {
                holder.tvDaysRemaining.setText("Finished");
                holder.tvDaysRemaining.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary)
                ));
            } else if (daysLeft <= 4) {
                holder.tvDaysRemaining.setText(daysLeft + " Days Left (Ends Soon)");
                holder.tvDaysRemaining.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(holder.itemView.getContext(), R.color.status_closed)
                ));
            } else {
                holder.tvDaysRemaining.setText(daysLeft + " Days Left");
                holder.tvDaysRemaining.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(holder.itemView.getContext(), R.color.status_open)
                ));
            }
        } catch (Exception e) {
            holder.tvEndDate.setText("Duration: " + prescription.getDurationDays() + " Days");
            holder.tvDaysRemaining.setText("Active");
            holder.tvDaysRemaining.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.primary)
            ));
        }

        // Show/hide view file button based on file availability
        if (prescription.getFilePath() != null && !prescription.getFilePath().trim().isEmpty()) {
            holder.btnViewFile.setVisibility(View.VISIBLE);
            holder.btnViewFile.setOnClickListener(v -> {
                if (fileClickListener != null) {
                    fileClickListener.onViewFileClick(prescription);
                }
            });
        } else {
            holder.btnViewFile.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return prescriptions == null ? 0 : prescriptions.size();
    }

    static class PrescriptionViewHolder extends RecyclerView.ViewHolder {
        TextView tvMedicineName, tvDosage, tvInstructions, tvStartDate, tvEndDate, tvDaysRemaining;
        Button btnViewFile;

        public PrescriptionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMedicineName = itemView.findViewById(R.id.tvItemMedicineName);
            tvDosage = itemView.findViewById(R.id.tvItemDosage);
            tvInstructions = itemView.findViewById(R.id.tvItemInstructions);
            tvStartDate = itemView.findViewById(R.id.tvItemStartDate);
            tvEndDate = itemView.findViewById(R.id.tvItemEndDate);
            tvDaysRemaining = itemView.findViewById(R.id.tvItemDaysRemaining);
            btnViewFile = itemView.findViewById(R.id.btnItemViewFile);
        }
    }
}
