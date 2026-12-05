package com.itismob.s03.wonder.pets.animospaces.ui.adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.itismob.s03.wonder.pets.animospaces.R;
import com.itismob.s03.wonder.pets.animospaces.data.ReservationRepository;
import com.itismob.s03.wonder.pets.animospaces.data.UserManager;
import com.itismob.s03.wonder.pets.animospaces.model.ScheduleSlot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ScheduleSlotAdapter extends RecyclerView.Adapter<ScheduleSlotAdapter.SlotViewHolder> {

    public interface OnSelectionChangedListener {
        void onSelectionChanged(int count);
    }

    private OnSelectionChangedListener selectionListener;
    private String roomCode = "";
    private String selectedDateString = "";

    public void setRoomCode(String roomCode) {
        this.roomCode = roomCode != null ? roomCode : "";
    }

    public void setSelectedDate(String dateStr) {
        this.selectedDateString = dateStr != null ? dateStr : "";
        notifyDataSetChanged();
    }

    public String getSelectedDateString() {
        return selectedDateString;
    }

    public void setOnSelectionChangedListener(OnSelectionChangedListener listener) {
        this.selectionListener = listener;
    }

    public void clearAllSelections() {
        for (ScheduleSlot s : allSlots) {
            s.setSelected(false);
        }
        notifyDataSetChanged();
        if (selectionListener != null) {
            selectionListener.onSelectionChanged(0);
        }
    }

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
        displayedSlots.clear();
        displayedSlots.addAll(allSlots);
        notifyDataSetChanged();
    }

    public void filterByDay(String day) {
        this.currentDayFilter = (day == null) ? "All" : day.trim();
        applyFilter();
    }

    public void filterByDate(int year, int month, int dayOfMonth) {
        Calendar cal = Calendar.getInstance();
        cal.set(year, month, dayOfMonth);
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
        String formattedDate = sdf.format(cal.getTime());

        SimpleDateFormat daySdf = new SimpleDateFormat("EEEE", Locale.US);
        String dayName = daySdf.format(cal.getTime());

        displayedSlots.clear();
        for (ScheduleSlot slot : allSlots) {
            String slotDay = slot.getDay() != null ? slot.getDay().trim() : "";
            if (slotDay.equalsIgnoreCase("All") || slotDay.isEmpty() || slotDay.equalsIgnoreCase(dayName) || slot.getDateFormatted().equalsIgnoreCase(formattedDate)) {
                displayedSlots.add(slot);
            }
        }
        notifyDataSetChanged();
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

    public List<ScheduleSlot> getSelectedSlots() {
        List<ScheduleSlot> selected = new ArrayList<>();
        for (ScheduleSlot s : allSlots) {
            if (s.isSelected()) {
                selected.add(s);
            }
        }
        return selected;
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
        String slotDate = !selectedDateString.isEmpty() ? selectedDateString : slot.getDateFormatted();
        boolean isReservedByAdmin = ReservationRepository.getInstance().isSlotReservedByApprovedReservation(roomCode, slotDate, slot.getSchedule());
        boolean hasClass = slot.getCourseCode() != null 
                && !slot.getCourseCode().trim().isEmpty() 
                && !slot.getCourseCode().trim().equalsIgnoreCase("NONE");

        if (!hasClass && !isReservedByAdmin) {
            holder.tvStatus.setText("🟢 Available");
            holder.tvStatus.setTextColor(Color.parseColor("#15803D"));
        } else {
            if (hasClass) {
                holder.tvStatus.setText("🔴 Class Scheduled");
            } else {
                holder.tvStatus.setText("🔴 Reserved");
            }
            holder.tvStatus.setTextColor(Color.parseColor("#B91C1C"));
        }

        // Selection styling
        if (slot.isSelected()) {
            holder.cardView.setCardBackgroundColor(Color.parseColor("#ECFDF5"));
            holder.cardView.setStrokeColor(Color.parseColor("#005A36"));
            holder.cardView.setStrokeWidth(3);
        } else {
            holder.cardView.setCardBackgroundColor(Color.parseColor("#F9FAFB"));
            holder.cardView.setStrokeColor(Color.parseColor("#E2E8F0"));
            holder.cardView.setStrokeWidth(1);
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

        String time = slot.getSchedule() != null && !slot.getSchedule().equalsIgnoreCase("NONE") ? slot.getSchedule() : "";
        
        if (!time.isEmpty()) {
            holder.tvTime.setText("⏰ " + time);
            holder.tvTime.setVisibility(View.VISIBLE);
        } else {
            holder.tvTime.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (!UserManager.getInstance().canReserve()) {
                Toast.makeText(v.getContext(), "Regular students can view schedules but cannot select time slots.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!hasClass && !isReservedByAdmin) {
                slot.setSelected(!slot.isSelected());
                notifyItemChanged(position);
                if (selectionListener != null) {
                    selectionListener.onSelectionChanged(getSelectedSlots().size());
                }
            } else {
                Toast.makeText(v.getContext(), "This time slot is already occupied or reserved.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public int getItemCount() {
        return displayedSlots.size();
    }

    static class SlotViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardView;
        TextView tvStatus;
        TextView tvCourse;
        TextView tvTime;

        SlotViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = (MaterialCardView) itemView;
            tvStatus = itemView.findViewById(R.id.tv_slot_status);
            tvCourse = itemView.findViewById(R.id.tv_slot_course);
            tvTime = itemView.findViewById(R.id.tv_slot_time);
        }
    }
}
