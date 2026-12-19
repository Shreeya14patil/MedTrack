package com.medtrack.app.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.medtrack.app.R;
import com.medtrack.app.model.Report;

import java.util.List;

public class ReportAdapter extends RecyclerView.Adapter<ReportAdapter.ReportViewHolder> {

    private List<Report> reports;
    private OnReportClickListener clickListener;

    public interface OnReportClickListener {
        void onViewReportClick(Report report);
    }

    public ReportAdapter(List<Report> reports, OnReportClickListener clickListener) {
        this.reports = reports;
        this.clickListener = clickListener;
    }

    public void updateList(List<Report> newReports) {
        this.reports = newReports;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ReportViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_report, parent, false);
        return new ReportViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReportViewHolder holder, int position) {
        Report report = reports.get(position);
        
        holder.tvTitle.setText(report.getTitle());
        
        // Format the upload date text (removes 'T' if ISO format)
        String uploadDate = report.getUploadDate();
        if (uploadDate != null) {
            uploadDate = uploadDate.replace("T", " ");
            if (uploadDate.contains(".")) {
                uploadDate = uploadDate.substring(0, uploadDate.lastIndexOf("."));
            }
            holder.tvDate.setText("Uploaded: " + uploadDate);
        } else {
            holder.tvDate.setText("Uploaded: N/A");
        }

        holder.btnView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onViewReportClick(report);
            }
        });
    }

    @Override
    public int getItemCount() {
        return reports == null ? 0 : reports.size();
    }

    static class ReportViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDate;
        Button btnView;

        public ReportViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvItemReportTitle);
            tvDate = itemView.findViewById(R.id.tvItemReportDate);
            btnView = itemView.findViewById(R.id.btnItemViewReportFile);
        }
    }
}
