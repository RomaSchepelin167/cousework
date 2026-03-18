package com.example.scheduleapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;

public class CalendarSubjectAdapter extends RecyclerView.Adapter<CalendarSubjectAdapter.ViewHolder> {
    private ArrayList<Subject> subjects;
    private OnItemClickListener itemClickListener;

    public interface OnItemClickListener {
        void onItemClick(Subject subject);
    }

    public CalendarSubjectAdapter(ArrayList<Subject> subjects) {
        this.subjects = subjects;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_calendar_subject, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Subject subject = subjects.get(position);

        holder.timeText.setText(subject.getStartTime() + " - " + subject.getEndTime());
        holder.nameText.setText(subject.getName());
        holder.teacherText.setText("👨‍🏫 " + subject.getTeacher());
        holder.roomText.setText("📍 ауд. " + subject.getRoom());

        holder.itemView.setOnClickListener(v -> {
            if (itemClickListener != null) {
                itemClickListener.onItemClick(subject);
            }
        });
    }

    @Override
    public int getItemCount() {
        return subjects.size();
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.itemClickListener = listener;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView timeText;
        TextView nameText;
        TextView teacherText;
        TextView roomText;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            timeText = itemView.findViewById(R.id.timeText);
            nameText = itemView.findViewById(R.id.nameText);
            teacherText = itemView.findViewById(R.id.teacherText);
            roomText = itemView.findViewById(R.id.roomText);
        }
    }
}