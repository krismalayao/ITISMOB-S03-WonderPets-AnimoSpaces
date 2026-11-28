package com.itismob.s03.wonder.pets.animospaces.ui.adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.itismob.s03.wonder.pets.animospaces.R;
import com.itismob.s03.wonder.pets.animospaces.model.ScheduleSlot;

import java.util.ArrayList;
import java.util.List;

public class ScheduleSlotAdapter extends RecyclerView.Adapter<ScheduleSlotAdapter.SlotViewHolder> {

    private final List<ScheduleSlot> allSlots = new ArrayList<>();
    private final List<ScheduleSlot> displayedSlots = new ArrayList<>();
    private String currentDayFilter = "All";

    public void setSlots(List<ScheduleSlot> slotList) {
        allSlots.clear();
        if (slotList != null) {
            allSlots.addAll(slotList);
            // Sort sequentially from Monday to Sunday, then by time
            allSlots.sort((s1, s2) -> {
                int r1 = getDayRank(s1.getDay());
                int r2 = getDayRank(s2.getDay());
                if (r1 != r2) {
                    return Integer.compare(r1, r2);
                }
                String t1 = s1.getSchedule() != null ? s1.getSchedule() : "";
                String t2 = s2.getSchedule() != null ? s2.getSchedule() : "";
                return t1.compareToIgnoreCase(t2);
            });
        }
        applyFilter();
    }

    public void filterByDay(String day) {
        this.currentDayFilter = (day == null) ? "All" : day.trim();
        applyFilter();
    }

    private void applyFilter() {
        displayedSlots.clear();
        for (ScheduleSlot slot : allSlots) {
            if (currentDayFilter.equalsIgnoreCase("All") || currentDayFilter.isEmpty()) {
                displayedSlots.add(slot);
            } else {
                String slotDay = slot.getDay() != null ? slot.getDay().trim() : "";
                if (slotDay.equalsIgnoreCase(currentDayFilter)) {
                    displayedSlots.add(slot);
                }
            }
        }
        notifyDataSetChanged();
    }

    private static int getDayRank(String day) {
        if (day == null) return 8;
        String d = day.trim().toLowerCase();
        if (d.contains("monday")) return 1;
        if (d.contains("tuesday")) return 2;
        if (d.contains("wednesday")) return 3;
        if (d.contains("thursday")) return 4;
        if (d.contains("friday")) return 5;
        if (d.contains("saturday")) return 6;
        if (d.contains("sunday")) return 7;
        return 8;
    }

    @NonNull
    @Override
    public SlotViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_schedule_slot, parent, false);
        return new SlotViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SlotViewHolder holder, int position) {
        ScheduleSlot slot = displayedSlots.get(position);

        if (slot.isAvailable()) {
            holder.tvStatus.setText("🟢 Available");
            holder.tvStatus.setTextColor(Color.parseColor("#15803D"));
        } else {
            holder.tvStatus.setText("🔴 Occupied / Reserved");
            holder.tvStatus.setTextColor(Color.parseColor("#B91C1C"));
        }

        String course = slot.getCourseCode() != null && !slot.getCourseCode().equalsIgnoreCase("NONE") && !slot.getCourseCode().isEmpty()
                ? slot.getCourseCode() + (slot.getSection() != null && !slot.getSection().equalsIgnoreCase("NONE") && !slot.getSection().isEmpty() ? " (" + slot.getSection() + ")" : "")
                : "";
        
        if (course.isEmpty()) {
            holder.tvCourse.setVisibility(View.GONE);
        } else {
            holder.tvCourse.setText(course);
            holder.tvCourse.setVisibility(View.VISIBLE);
        }

        String day = slot.getDay() != null && !slot.getDay().equalsIgnoreCase("NONE") ? slot.getDay() : "";
        String time = slot.getSchedule() != null && !slot.getSchedule().equalsIgnoreCase("NONE") ? slot.getSchedule() : "";
        
        if (!day.isEmpty() || !time.isEmpty()) {
            holder.tvTime.setText(day + (day.isEmpty() || time.isEmpty() ? "" : " @ ") + time);
            holder.tvTime.setVisibility(View.VISIBLE);
        } else {
            holder.tvTime.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return displayedSlots.size();
    }

    static class SlotViewHolder extends RecyclerView.ViewHolder {
        TextView tvStatus;
        TextView tvCourse;
        TextView tvTime;

        SlotViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStatus = itemView.findViewById(R.id.tv_slot_status);
            tvCourse = itemView.findViewById(R.id.tv_slot_course);
            tvTime = itemView.findViewById(R.id.tv_slot_time);
        }
    }
}
