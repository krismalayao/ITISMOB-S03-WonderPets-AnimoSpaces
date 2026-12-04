package com.itismob.s03.wonder.pets.animospaces.ui.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.itismob.s03.wonder.pets.animospaces.R;
import com.itismob.s03.wonder.pets.animospaces.data.ReservationRepository;
import com.itismob.s03.wonder.pets.animospaces.model.Reservation;
import com.itismob.s03.wonder.pets.animospaces.model.ReservationStatus;
import com.itismob.s03.wonder.pets.animospaces.ui.adapter.AdminReservationAdapter;
import com.itismob.s03.wonder.pets.animospaces.util.BottomNavHelper;

import java.util.ArrayList;
import java.util.List;

public class AdminActivity extends AppCompatActivity {

    private ReservationRepository reservationRepository;
    private RecyclerView rvAdminReservations;
    private TextView tvPendingCount;
    private TextView tvApprovedCount;
    private TextView tvEmpty;
    private AdminReservationAdapter adapter;

    private boolean showOnlyPending = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin);

        View rootLayout = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        reservationRepository = ReservationRepository.getInstance();

        tvPendingCount = findViewById(R.id.tv_stat_pending_count);
        tvApprovedCount = findViewById(R.id.tv_stat_approved_count);
        tvEmpty = findViewById(R.id.tv_admin_empty);
        rvAdminReservations = findViewById(R.id.rv_admin_reservations);

        TabLayout tabLayout = findViewById(R.id.tab_layout_admin);
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                showOnlyPending = (tab.getPosition() == 0);
                loadReservations();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        setupRecyclerView();
        BottomNavHelper.setupBottomNav(this, 2); // Highlight Approvals Tab (Index 2)
        loadReservations();
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavHelper.setupBottomNav(this, 2);
        loadReservations();
    }

    private void setupRecyclerView() {
        rvAdminReservations.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AdminReservationAdapter(new AdminReservationAdapter.OnAdminActionListener() {
            @Override
            public void onApprove(Reservation reservation) {
                reservationRepository.approveReservation(reservation.getId());
                Toast.makeText(AdminActivity.this, "Reservation APPROVED!", Toast.LENGTH_SHORT).show();
                loadReservations();
            }

            @Override
            public void onReject(Reservation reservation) {
                showRejectDialog(reservation);
            }

            @Override
            public void onModify(Reservation reservation) {
                showModifyDialog(reservation);
            }

            @Override
            public void onDelete(Reservation reservation) {
                BottomSheetDialog dialog = new BottomSheetDialog(AdminActivity.this);
                View dialogView = getLayoutInflater().inflate(R.layout.layout_delete_reservation_dialog, null);
                dialog.setContentView(dialogView);

                TextView tvSubtitle = dialogView.findViewById(R.id.tv_delete_subtitle);
                MaterialButton btnCancel = dialogView.findViewById(R.id.btn_delete_cancel);
                MaterialButton btnConfirm = dialogView.findViewById(R.id.btn_delete_confirm);

                tvSubtitle.setText("Are you sure you want to delete the reservation for Room " + reservation.getRoomCode() + "?");

                btnCancel.setOnClickListener(v -> dialog.dismiss());
                btnConfirm.setOnClickListener(v -> {
                    reservationRepository.deleteReservation(reservation.getId());
                    Toast.makeText(AdminActivity.this, "Reservation deleted.", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                    loadReservations();
                });

                dialog.show();
            }
        });

        rvAdminReservations.setAdapter(adapter);
    }

    private void showRejectDialog(Reservation reservation) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View dialogView = getLayoutInflater().inflate(R.layout.layout_reject_reservation_dialog, null);
        dialog.setContentView(dialogView);

        TextView tvSubtitle = dialogView.findViewById(R.id.tv_reject_subtitle);
        TextInputEditText etReason = dialogView.findViewById(R.id.et_reject_reason);
        MaterialButton btnCancel = dialogView.findViewById(R.id.btn_reject_cancel);
        MaterialButton btnReject = dialogView.findViewById(R.id.btn_reject_confirm);

        tvSubtitle.setText("Enter rejection reason for Room " + reservation.getRoomCode());

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnReject.setOnClickListener(v -> {
            String reason = etReason.getText() != null ? etReason.getText().toString().trim() : "";
            if (reason.isEmpty()) {
                reason = "Rejected by Admin";
            }
            reservationRepository.rejectReservation(reservation.getId(), reason);
            Toast.makeText(AdminActivity.this, "Reservation REJECTED.", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            loadReservations();
        });

        dialog.show();
    }

    private void showModifyDialog(Reservation reservation) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View dialogView = getLayoutInflater().inflate(R.layout.layout_modify_reservation_dialog, null);
        dialog.setContentView(dialogView);

        TextView tvSubtitle = dialogView.findViewById(R.id.tv_modify_subtitle);
        TextInputEditText etRoomCode = dialogView.findViewById(R.id.et_modify_room_code);
        TextInputEditText etDate = dialogView.findViewById(R.id.et_modify_date);
        TextInputEditText etTimeSlot = dialogView.findViewById(R.id.et_modify_time_slot);
        MaterialButton btnCancel = dialogView.findViewById(R.id.btn_modify_cancel);
        MaterialButton btnUpdate = dialogView.findViewById(R.id.btn_modify_update);

        tvSubtitle.setText("Update details for Room " + reservation.getRoomCode());
        etRoomCode.setText(reservation.getRoomCode());
        etDate.setText(reservation.getDateString());
        etTimeSlot.setText(reservation.getTimeSlot());

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnUpdate.setOnClickListener(v -> {
            String newRoom = etRoomCode.getText() != null ? etRoomCode.getText().toString().trim() : "";
            String newDate = etDate.getText() != null ? etDate.getText().toString().trim() : "";
            String newTime = etTimeSlot.getText() != null ? etTimeSlot.getText().toString().trim() : "";
            if (!newTime.isEmpty() && !newDate.isEmpty()) {
                reservationRepository.modifyReservation(reservation.getId(), newTime, newDate, newRoom);
                Toast.makeText(AdminActivity.this, "Reservation updated successfully.", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                loadReservations();
            } else {
                Toast.makeText(this, "Please enter valid date and time slot.", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    private void loadReservations() {
        List<Reservation> all = reservationRepository.getAllReservations();
        int pendingNum = 0;
        int approvedNum = 0;

        for (Reservation r : all) {
            if (r.getStatus() == ReservationStatus.PENDING) pendingNum++;
            if (r.getStatus() == ReservationStatus.APPROVED) approvedNum++;
        }

        tvPendingCount.setText(String.valueOf(pendingNum));
        tvApprovedCount.setText(String.valueOf(approvedNum));

        List<Reservation> displayed = new ArrayList<>();
        if (showOnlyPending) {
            for (Reservation r : all) {
                if (r.getStatus() == ReservationStatus.PENDING) displayed.add(r);
            }
        } else {
            displayed.addAll(all);
        }

        adapter.setReservations(displayed);

        if (displayed.isEmpty()) {
            rvAdminReservations.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
        } else {
            rvAdminReservations.setVisibility(View.VISIBLE);
            tvEmpty.setVisibility(View.GONE);
        }
    }
}