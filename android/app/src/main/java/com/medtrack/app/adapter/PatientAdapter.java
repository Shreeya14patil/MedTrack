package com.medtrack.app.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.medtrack.app.R;
import com.medtrack.app.model.User;

import java.util.List;

public class PatientAdapter extends RecyclerView.Adapter<PatientAdapter.PatientViewHolder> {

    private List<User> patients;
    private OnPatientClickListener clickListener;

    public interface OnPatientClickListener {
        void onPatientClick(User patient);
    }

    public PatientAdapter(List<User> patients, OnPatientClickListener clickListener) {
        this.patients = patients;
        this.clickListener = clickListener;
    }

    public void updateList(List<User> newPatients) {
        this.patients = newPatients;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PatientViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_patient, parent, false);
        return new PatientViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PatientViewHolder holder, int position) {
        User patient = patients.get(position);
        holder.tvName.setText(patient.getName());
        holder.tvSub.setText("Age: " + (patient.getAge() != null ? patient.getAge() : "N/A") 
                + " | Phone: " + (patient.getPhone() != null ? patient.getPhone() : "N/A"));
        holder.tvVillage.setText("Village: " + (patient.getVillage() != null ? patient.getVillage() : "N/A"));
        holder.tvDisease.setText("Disease: " + (patient.getDisease() != null ? patient.getDisease() : "N/A"));

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onPatientClick(patient);
            }
        });
    }

    @Override
    public int getItemCount() {
        return patients == null ? 0 : patients.size();
    }

    static class PatientViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvSub, tvVillage, tvDisease;

        public PatientViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvItemPatientName);
            tvSub = itemView.findViewById(R.id.tvItemPatientSub);
            tvVillage = itemView.findViewById(R.id.tvItemPatientVillage);
            tvDisease = itemView.findViewById(R.id.tvItemPatientDisease);
        }
    }
}
