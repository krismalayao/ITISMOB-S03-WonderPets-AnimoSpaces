package com.itismob.s03.wonder.pets.animospaces.util;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.itismob.s03.wonder.pets.animospaces.R;
import com.itismob.s03.wonder.pets.animospaces.data.ReservationRepository;
import com.itismob.s03.wonder.pets.animospaces.model.NotificationItem;
import com.itismob.s03.wonder.pets.animospaces.ui.adapter.NotificationAdapter;

import java.util.List;

public class NotificationBottomSheetHelper {

    public static void showNotificationsDialog(Context context) {
        if (context == null) return;

        BottomSheetDialog dialog = new BottomSheetDialog(context);
        View dialogView = LayoutInflater.from(context).inflate(R.layout.layout_notifications_dialog, null);
        dialog.setContentView(dialogView);

        RecyclerView rv = dialogView.findViewById(R.id.rv_notifications);
        TextView tvEmpty = dialogView.findViewById(R.id.tv_empty_notifications);
        MaterialButton btnMarkAllRead = dialogView.findViewById(R.id.btn_mark_all_read);

        rv.setLayoutManager(new LinearLayoutManager(context));
        final NotificationAdapter[] adapterHolder = new NotificationAdapter[1];
        adapterHolder[0] = new NotificationAdapter((item, position) -> {
            item.setRead(true);
            if (adapterHolder[0] != null) {
                adapterHolder[0].notifyItemChanged(position);
            }
        });
        NotificationAdapter adapter = adapterHolder[0];
        rv.setAdapter(adapter);

        List<NotificationItem> items = ReservationRepository.getInstance().getNotifications();
        adapter.setNotifications(items);

        if (items.isEmpty()) {
            rv.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
        } else {
            rv.setVisibility(View.VISIBLE);
            tvEmpty.setVisibility(View.GONE);
        }

        if (btnMarkAllRead != null) {
            btnMarkAllRead.setOnClickListener(v -> {
                ReservationRepository.getInstance().markAllNotificationsAsRead();
                adapter.setNotifications(ReservationRepository.getInstance().getNotifications());
                Toast.makeText(context, "All notifications marked as read.", Toast.LENGTH_SHORT).show();
            });
        }

        dialog.show();
    }
}
