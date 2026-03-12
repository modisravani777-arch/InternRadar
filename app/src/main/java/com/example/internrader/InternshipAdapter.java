package com.example.internrader;

import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class InternshipAdapter extends RecyclerView.Adapter<InternshipAdapter.ViewHolder> {

    private List<VerificationResponse> fullList;
    private List<VerificationResponse> displayedList;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(VerificationResponse item);
    }

    public InternshipAdapter(List<VerificationResponse> internshipList, OnItemClickListener listener) {
        this.fullList = internshipList;
        this.displayedList = new ArrayList<>(internshipList);
        this.listener = listener;
    }

    public void updateList(List<VerificationResponse> newList) {
        this.fullList = newList;
        this.displayedList = new ArrayList<>(newList);
        notifyDataSetChanged();
    }

    public void filter(String query) {
        displayedList.clear();
        if (query.isEmpty()) {
            displayedList.addAll(fullList);
        } else {
            String filterPattern = query.toLowerCase().trim();
            for (VerificationResponse item : fullList) {
                if ((item.getCompanyName() != null && item.getCompanyName().toLowerCase().contains(filterPattern)) ||
                    (item.getRole() != null && item.getRole().toLowerCase().contains(filterPattern))) {
                    displayedList.add(item);
                }
            }
        }
        notifyDataSetChanged();
    }

    public void removeItem(int position) {
        VerificationResponse itemToRemove = displayedList.get(position);
        fullList.remove(itemToRemove);
        displayedList.remove(position);
        notifyItemRemoved(position);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_internship, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        VerificationResponse item = displayedList.get(position);
        
        holder.tvStatus.setText(item.getVerificationStatus());
        holder.tvStatus.setTextColor(holder.itemView.getResources().getColor(
                item.isReal() ? android.R.color.holo_green_dark : android.R.color.holo_red_dark));
        
        holder.tvCompany.setText(item.getCompanyName() != null ? item.getCompanyName() : "N/A");
        holder.tvRole.setText(item.getRole() != null ? item.getRole() : "N/A");
        holder.tvStipend.setText("Stipend: " + (item.getStipend() != null ? item.getStipend() : "N/A"));
        
        if (item.getApplyLink() != null && !item.getApplyLink().isEmpty() && !item.getApplyLink().equals("N/A")) {
            holder.tvLink.setVisibility(View.VISIBLE);
        } else {
            holder.tvLink.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> listener.onItemClick(item));
    }

    @Override
    public int getItemCount() {
        return displayedList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvStatus, tvCompany, tvRole, tvStipend, tvLink;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvCompany = itemView.findViewById(R.id.tvCompany);
            tvRole = itemView.findViewById(R.id.tvRole);
            tvStipend = itemView.findViewById(R.id.tvStipend);
            tvLink = itemView.findViewById(R.id.tvLink);
        }
    }
}
