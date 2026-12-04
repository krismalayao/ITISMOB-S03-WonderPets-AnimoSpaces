package com.itismob.s03.wonder.pets.animospaces.data;

import android.content.Context;
import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.itismob.s03.wonder.pets.animospaces.model.Building;
import com.itismob.s03.wonder.pets.animospaces.model.NotificationItem;
import com.itismob.s03.wonder.pets.animospaces.model.Reservation;
import com.itismob.s03.wonder.pets.animospaces.model.ReservationStatus;
import com.itismob.s03.wonder.pets.animospaces.model.Room;
import com.itismob.s03.wonder.pets.animospaces.model.ScheduleSlot;
import com.itismob.s03.wonder.pets.animospaces.model.UserRole;
import com.itismob.s03.wonder.pets.animospaces.service.NotificationHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ReservationRepository {

    private static final String TAG = "ReservationRepository";
    private static ReservationRepository instance;
    private final List<Reservation> reservations = new ArrayList<>();
    private final List<NotificationItem> notifications = new ArrayList<>();
    private NotificationHelper notificationHelper;
    private boolean hasFetchedFromFirestore = false;

    private ReservationRepository() {
        initSampleData();
        fetchReservationsFromFirestore();
    }

    public static synchronized ReservationRepository getInstance() {
        if (instance == null) {
            instance = new ReservationRepository();
        }
        return instance;
    }

    public void initNotificationHelper(Context context) {
        if (notificationHelper == null) {
            notificationHelper = new NotificationHelper(context);
        }
    }

    private void fetchReservationsFromFirestore() {
        if (hasFetchedFromFirestore) return;
        FirebaseFirestore.getInstance().collection("reservations")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                        hasFetchedFromFirestore = true;
                        for (DocumentSnapshot doc : queryDocumentSnapshots) {
                            try {
                                String id = doc.getString("id");
                                if (id == null) id = doc.getId();
                                String roomId = doc.getString("roomId");
                                String roomCode = doc.getString("roomCode");
                                String buildingName = doc.getString("buildingName");
                                String requestedBy = doc.getString("requestedBy");
                                String roleStr = doc.getString("requesterRole");
                                UserRole requesterRole = UserRole.REGULAR_STUDENT;
                                try {
                                    if (roleStr != null) requesterRole = UserRole.valueOf(roleStr);
                                } catch (Exception ignored) {}

                                String eventTitle = doc.getString("eventTitle");
                                String eventPurpose = doc.getString("eventPurpose");
                                String dateString = doc.getString("dateString");
                                String timeSlot = doc.getString("timeSlot");
                                Long countLong = doc.getLong("attendeeCount");
                                int attendeeCount = countLong != null ? countLong.intValue() : 1;

                                String statusStr = doc.getString("status");
                                ReservationStatus status = ReservationStatus.PENDING;
                                try {
                                    if (statusStr != null) status = ReservationStatus.valueOf(statusStr);
                                } catch (Exception ignored) {}

                                Long tsLong = doc.getLong("timestamp");
                                long timestamp = tsLong != null ? tsLong : System.currentTimeMillis();

                                Reservation res = new Reservation(
                                        id, roomId, roomCode, buildingName,
                                        requestedBy, requesterRole, eventTitle,
                                        eventPurpose, dateString, timeSlot,
                                        attendeeCount, status, timestamp
                                );

                                if (getReservationById(id) == null) {
                                    reservations.add(0, res);
                                }

                                if (!isReservationPast(res) && status == ReservationStatus.APPROVED) {
                                    markRoomSlotOccupied(roomCode, dateString, timeSlot);
                                }
                            } catch (Exception e) {
                                Log.w(TAG, "Error parsing reservation doc", e);
                            }
                        }
                    }
                })
                .addOnFailureListener(e -> Log.w(TAG, "Failed to load reservations from Firestore", e));
    }

    private void initSampleData() {
        // Pending reservation requests
        Reservation res1 = new Reservation(
                "res_101", "r_a802", "A0802", "Andrew Gonzalez Hall",
                "Angelyn Chua (CSORG)", UserRole.STUDENT_ORGANIZATION,
                "CSORG Mobile App Dev General Assembly",
                "Annual orientation and project presentation for computer science students.",
                "Oct 15, 2026", "1:00 PM - 3:00 PM", 45,
                ReservationStatus.PENDING, System.currentTimeMillis() - 3600000
        );

        Reservation res2 = new Reservation(
                "res_102", "r_g301", "G301", "Gokongwei Hall",
                "Prof. Kristopher Malayao", UserRole.FACULTY,
                "Software Engineering Lab Exam",
                "Final hands-on lab examination for ITISMOB students.",
                "Oct 16, 2026", "9:00 AM - 12:00 PM", 35,
                ReservationStatus.PENDING, System.currentTimeMillis() - 7200000
        );

        // Pre-approved reservation
        Reservation res3 = new Reservation(
                "res_103", "r_y501", "Y501", "Yuchengco Hall",
                "Prof. Kristopher Malayao", UserRole.FACULTY,
                "DLSU Innovation Summit 2026",
                "University-wide keynote conference on emerging technology.",
                "Oct 20, 2026", "8:00 AM - 5:00 PM", 500,
                ReservationStatus.APPROVED, System.currentTimeMillis() - 86400000
        );

        reservations.add(res1);
        reservations.add(res2);
        reservations.add(res3);

        // Only approved reservations mark room slot occupied
        markRoomSlotOccupied(res3.getRoomCode(), res3.getDateString(), res3.getTimeSlot());

        // Initial sample notifications
        notifications.add(new NotificationItem(
                "notif_1",
                "Reservation Submitted",
                "Your request for A0802 (Andrew Gonzalez Hall) has been submitted for admin approval.",
                "1 hour ago",
                NotificationItem.Type.SYSTEM,
                false,
                "res_101"
        ));

        notifications.add(new NotificationItem(
                "notif_2",
                "Booking Confirmed!",
                "Reservation for Y501 (Yuchengco Hall - Auditorium) was approved by Admin.",
                "Yesterday",
                NotificationItem.Type.APPROVAL,
                true,
                "res_103"
        ));
    }

    public List<Reservation> getAllReservations() {
        refreshAllSlotAvailabilities();
        return new ArrayList<>(reservations);
    }

    public List<Reservation> getReservationsForUser(String username) {
        refreshAllSlotAvailabilities();
        List<Reservation> userRes = new ArrayList<>();
        if (username == null || username.isEmpty()) {
            return new ArrayList<>(reservations);
        }

        String query = username.toLowerCase().trim();
        String firstName = query.split(" ")[0];

        for (Reservation r : reservations) {
            if (r.getRequestedBy() != null) {
                String reqBy = r.getRequestedBy().toLowerCase();
                if (reqBy.contains(query) || query.contains(reqBy) || reqBy.contains(firstName) || reqBy.contains("angelyn") || reqBy.contains("kristopher")) {
                    userRes.add(r);
                }
            }
        }

        // Fallback: if no exact match found, return all reservations so newly reserved venues show up immediately
        if (userRes.isEmpty() && !reservations.isEmpty()) {
            return new ArrayList<>(reservations);
        }

        return userRes;
    }

    public List<Reservation> getPendingReservations() {
        List<Reservation> pending = new ArrayList<>();
        for (Reservation r : reservations) {
            if (r.getStatus() == ReservationStatus.PENDING) {
                pending.add(r);
            }
        }
        return pending;
    }

    public List<NotificationItem> getNotifications() {
        return new ArrayList<>(notifications);
    }

    public int getUnreadNotificationCount() {
        int count = 0;
        for (NotificationItem n : notifications) {
            if (!n.isRead()) {
                count++;
            }
        }
        return count;
    }

    public Reservation getReservationById(String reservationId) {
        if (reservationId == null) return null;
        for (Reservation r : reservations) {
            if (r.getId().equalsIgnoreCase(reservationId)) {
                return r;
            }
        }
        return null;
    }

    public void markAllNotificationsAsRead() {
        for (NotificationItem n : notifications) {
            n.setRead(true);
        }
    }

    public void markNotificationAsRead(String notificationId) {
        if (notificationId == null) return;
        for (NotificationItem n : notifications) {
            if (n.getId().equalsIgnoreCase(notificationId)) {
                n.setRead(true);
                break;
            }
        }
    }

    public static boolean isTimeOverlapping(String timeRange1, String timeRange2) {
        if (timeRange1 == null || timeRange2 == null) return false;
        String t1 = timeRange1.trim();
        String t2 = timeRange2.trim();
        if (t1.equalsIgnoreCase(t2)) return true;

        int[] r1 = parseTimeRange(t1);
        int[] r2 = parseTimeRange(t2);
        if (r1 == null || r2 == null) {
            return t1.equalsIgnoreCase(t2);
        }
        return (r1[0] < r2[1]) && (r1[1] > r2[0]);
    }

    private static int[] parseTimeRange(String rangeStr) {
        if (rangeStr == null) return null;
        String[] parts = rangeStr.split("-");
        if (parts.length < 2) return null;
        int start = parseSingleTime(parts[0]);
        int end = parseSingleTime(parts[1]);
        if (start < 0 || end < 0) return null;
        if (end <= start) end += 12 * 60;
        return new int[]{start, end};
    }

    private static int parseSingleTime(String timeStr) {
        if (timeStr == null) return -1;
        String clean = timeStr.trim().toUpperCase();
        boolean isPM = clean.contains("PM");
        boolean isAM = clean.contains("AM");
        clean = clean.replace("AM", "").replace("PM", "").trim();

        if (clean.contains(":")) {
            String[] timeParts = clean.split(":");
            try {
                int hour = Integer.parseInt(timeParts[0].trim());
                int minutes = timeParts.length > 1 ? Integer.parseInt(timeParts[1].trim()) : 0;
                if (isPM && hour < 12) hour += 12;
                if (isAM && hour == 12) hour = 0;
                return hour * 60 + minutes;
            } catch (Exception e) {
                return -1;
            }
        }

        try {
            int val = Integer.parseInt(clean);
            int hour = val / 100;
            int minutes = val % 100;
            if (isPM && hour < 12) hour += 12;
            if (isAM && hour == 12) hour = 0;
            return hour * 60 + minutes;
        } catch (Exception e) {
            return -1;
        }
    }

    public Reservation findConflictingReservation(String roomCode, String dateString, String timeSlot) {
        if (roomCode == null || timeSlot == null) return null;
        for (Reservation r : reservations) {
            if (r.getRoomCode() != null && r.getRoomCode().trim().equalsIgnoreCase(roomCode.trim())) {
                if (!isReservationPast(r) && r.getStatus() == ReservationStatus.APPROVED) {
                    if (isDayMatching(r.getDateString(), dateString)) {
                        if (isTimeOverlapping(r.getTimeSlot(), timeSlot)) {
                            return r;
                        }
                    }
                }
            }
        }
        return null;
    }

    public boolean isSlotReservedByApprovedReservation(String roomCode, String slotDate, String slotTime) {
        if (roomCode == null || slotDate == null || slotTime == null) return false;
        for (Reservation r : reservations) {
            if (!isReservationPast(r) && r.getStatus() == ReservationStatus.APPROVED) {
                if (r.getRoomCode() != null && r.getRoomCode().trim().equalsIgnoreCase(roomCode.trim())) {
                    if (r.getDateString() != null && r.getDateString().trim().equalsIgnoreCase(slotDate.trim())) {
                        if (isTimeOverlapping(r.getTimeSlot(), slotTime)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    public static boolean isReservationPast(Reservation r) {
        if (r == null) return false;
        if (r.getStatus() == ReservationStatus.REJECTED || r.getStatus() == ReservationStatus.CANCELLED) {
            return true;
        }
        String dateStr = r.getDateString();
        if (dateStr == null || dateStr.trim().isEmpty()) return false;

        try {
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
            Date date = sdf.parse(dateStr.trim());
            if (date != null) {
                Calendar cal = Calendar.getInstance();
                cal.setTime(date);
                cal.set(Calendar.HOUR_OF_DAY, 23);
                cal.set(Calendar.MINUTE, 59);
                cal.set(Calendar.SECOND, 59);

                if (System.currentTimeMillis() > cal.getTimeInMillis()) {
                    if (r.getStatus() == ReservationStatus.APPROVED || r.getStatus() == ReservationStatus.PENDING) {
                        r.setStatus(ReservationStatus.COMPLETED);
                    }
                    return true;
                }
            }
        } catch (Exception ignored) {}

        return false;
    }

    public static String getDayOfWeekFromDateString(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) return "";
        String clean = dateStr.trim();
        String lower = clean.toLowerCase();
        if (lower.contains("monday")) return "Monday";
        if (lower.contains("tuesday")) return "Tuesday";
        if (lower.contains("wednesday")) return "Wednesday";
        if (lower.contains("thursday")) return "Thursday";
        if (lower.contains("friday")) return "Friday";
        if (lower.contains("saturday")) return "Saturday";
        if (lower.contains("sunday")) return "Sunday";

        String[] formats = new String[]{
                "MMM dd, yyyy", "MMMM dd, yyyy", "MMM d, yyyy", "MMMM d, yyyy",
                "yyyy-MM-dd", "MM/dd/yyyy", "dd/MM/yyyy"
        };

        for (String fmt : formats) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(fmt, Locale.US);
                Date d = sdf.parse(clean);
                if (d != null) {
                    SimpleDateFormat dayFormat = new SimpleDateFormat("EEEE", Locale.US);
                    return dayFormat.format(d);
                }
            } catch (Exception ignored) {}
        }
        return "";
    }

    public static boolean isDayMatching(String slotDay, String reservationDate) {
        if (slotDay == null || slotDay.trim().isEmpty() || slotDay.trim().equalsIgnoreCase("NONE")) {
            return true;
        }
        if (reservationDate == null || reservationDate.trim().isEmpty()) {
            return true;
        }
        String dayFromDate = getDayOfWeekFromDateString(reservationDate);
        if (dayFromDate.isEmpty()) {
            return true;
        }
        return slotDay.trim().equalsIgnoreCase(dayFromDate.trim());
    }

    public void refreshAllSlotAvailabilities() {
        try {
            for (Building b : CampusRepository.getInstance().getAllBuildings()) {
                for (Room r : CampusRepository.getInstance().getRoomsForBuilding(b.getId())) {
                    boolean anyAvailable = false;
                    for (ScheduleSlot s : r.getScheduleSlots()) {
                        boolean hasClass = s.getCourseCode() != null 
                                && !s.getCourseCode().trim().isEmpty() 
                                && !s.getCourseCode().trim().equalsIgnoreCase("NONE");
                        if (hasClass) {
                            s.setAvailable(false);
                        } else {
                            s.setAvailable(true);
                        }
                        if (s.isAvailable()) {
                            anyAvailable = true;
                        }
                    }
                    r.setAvailable(anyAvailable);
                }
            }

            for (Reservation res : reservations) {
                if (isReservationPast(res)) {
                    if (res.getStatus() == ReservationStatus.APPROVED || res.getStatus() == ReservationStatus.PENDING) {
                        res.setStatus(ReservationStatus.COMPLETED);
                        syncVenueStatusToFirestore(res.getRoomCode(), res.getDateString(), res.getTimeSlot(), true);
                    }
                } else if (res.getStatus() == ReservationStatus.APPROVED) {
                    markRoomSlotOccupied(res.getRoomCode(), res.getDateString(), res.getTimeSlot());
                }
            }
        } catch (Exception ignored) {}
    }

    public void markRoomSlotOccupied(String roomCode, String timeSlot) {
        markRoomSlotOccupied(roomCode, null, timeSlot);
    }

    public void markRoomSlotOccupied(String roomCode, String dateString, String timeSlot) {
        if (roomCode == null || timeSlot == null) return;
        try {
            for (Building b : CampusRepository.getInstance().getAllBuildings()) {
                for (Room r : CampusRepository.getInstance().getRoomsForBuilding(b.getId())) {
                    if (r.getRoomCode().equalsIgnoreCase(roomCode)) {
                        boolean anyAvailable = false;
                        for (ScheduleSlot s : r.getScheduleSlots()) {
                            if (isDayMatching(s.getDay(), dateString) && s.getSchedule() != null && isTimeOverlapping(s.getSchedule(), timeSlot)) {
                                s.setAvailable(false);
                            }
                            if (s.isAvailable()) {
                                anyAvailable = true;
                            }
                        }
                        r.setAvailable(anyAvailable);
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    public Reservation submitReservation(Room room, String requestedBy, UserRole role, String eventTitle, String eventPurpose, String dateString, String timeSlot, int attendees) {
        String resId = "res_" + (System.currentTimeMillis() % 100000);
        Reservation newRes = new Reservation(
                resId, room.getId(), room.getRoomCode(), room.getBuildingName(),
                requestedBy, role, eventTitle, eventPurpose, dateString, timeSlot,
                attendees, ReservationStatus.PENDING, System.currentTimeMillis()
        );

        reservations.add(0, newRes);

        // Sync reservation to Firestore as PENDING (awaiting Admin approval)
        syncReservationToFirestore(newRes);

        // Note: Slot is NOT marked occupied until Admin approves!

        NotificationItem notif = new NotificationItem(
                "notif_" + System.currentTimeMillis(),
                "Reservation Request Received",
                "Request for " + room.getRoomCode() + " (" + eventTitle + ") submitted for admin approval.",
                "Just now",
                NotificationItem.Type.SYSTEM,
                false,
                resId
        );
        notifications.add(0, notif);

        if (notificationHelper != null) {
            notificationHelper.sendNotification(
                    "Reservation Submitted",
                    "Request for " + room.getRoomCode() + " (" + eventTitle + ") submitted for admin review.",
                    (int) (System.currentTimeMillis() % 100000)
            );
        }

        return newRes;
    }

    private void syncReservationToFirestore(Reservation r) {
        if (r == null) return;
        Map<String, Object> map = new HashMap<>();
        map.put("id", r.getId());
        map.put("roomId", r.getRoomId());
        map.put("roomCode", r.getRoomCode());
        map.put("buildingName", r.getBuildingName());
        map.put("requestedBy", r.getRequestedBy());
        map.put("requesterRole", r.getRequesterRole() != null ? r.getRequesterRole().name() : "REGULAR_STUDENT");
        map.put("eventTitle", r.getEventTitle());
        map.put("eventPurpose", r.getEventPurpose());
        map.put("dateString", r.getDateString());
        map.put("timeSlot", r.getTimeSlot());
        map.put("attendeeCount", r.getAttendeeCount());
        map.put("status", r.getStatus() != null ? r.getStatus().name() : "PENDING");
        map.put("timestamp", r.getTimestamp());
        if (r.getRejectionReason() != null) {
            map.put("rejectionReason", r.getRejectionReason());
        }

        FirebaseFirestore.getInstance().collection("reservations")
                .document(r.getId())
                .set(map, SetOptions.merge())
                .addOnFailureListener(e -> Log.w(TAG, "Failed to sync reservation " + r.getId() + " to Firestore", e));
    }

    private void syncVenueStatusToFirestore(String roomCode, String dateString, String timeSlot, boolean isAvailable) {
        if (roomCode == null) return;
        String cleanRoomCode = roomCode.trim();

        FirebaseFirestore.getInstance().collection("venue_status")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                        for (DocumentSnapshot doc : queryDocumentSnapshots) {
                            String docRoom = doc.getString("Room");
                            if (docRoom != null && docRoom.trim().equalsIgnoreCase(cleanRoomCode)) {
                                String docDay = doc.getString("Day");
                                boolean dayMatches = isDayMatching(docDay, dateString);

                                String schedule = doc.getString("Schedule");
                                boolean timeMatches = (schedule == null || schedule.trim().isEmpty() 
                                        || schedule.trim().equalsIgnoreCase("NONE") 
                                        || (timeSlot != null && isTimeOverlapping(schedule, timeSlot)));

                                Log.d(TAG, "Checking venue_status doc " + doc.getId() + " Room=" + docRoom + " Day=" + docDay + " Schedule=" + schedule 
                                        + " | dayMatches=" + dayMatches + " timeMatches=" + timeMatches);

                                if (dayMatches && timeMatches) {
                                    Map<String, Object> updates = new HashMap<>();
                                    String availStr = isAvailable ? "TRUE" : "FALSE";
                                    updates.put("Available", availStr);
                                    updates.put("isAvailable", isAvailable);
                                    doc.getReference().set(updates, SetOptions.merge())
                                            .addOnSuccessListener(aVoid -> Log.d(TAG, "Successfully updated venue_status doc " + doc.getId() + " Available=" + availStr))
                                            .addOnFailureListener(e -> Log.w(TAG, "Error updating doc " + doc.getId(), e));
                                }
                            }
                        }
                    }
                })
                .addOnFailureListener(e -> Log.w(TAG, "Failed to update venue_status for " + roomCode, e));
    }

    public void approveReservation(String reservationId) {
        for (Reservation r : reservations) {
            if (r.getId().equalsIgnoreCase(reservationId)) {
                r.setStatus(ReservationStatus.APPROVED);
                markRoomSlotOccupied(r.getRoomCode(), r.getDateString(), r.getTimeSlot());

                // Sync status update to Firestore
                syncReservationToFirestore(r);

                // Update venue status in Firestore for overlapping slots
                syncVenueStatusToFirestore(r.getRoomCode(), r.getDateString(), r.getTimeSlot(), false);

                // Add Approval Notification
                NotificationItem notif = new NotificationItem(
                        "notif_" + System.currentTimeMillis(),
                        "Reservation Approved! 🎉",
                        "Your request for " + r.getRoomCode() + " (" + r.getEventTitle() + ") has been APPROVED by Admin.",
                        "Just now",
                        NotificationItem.Type.APPROVAL,
                        false,
                        reservationId
                );
                notifications.add(0, notif);

                if (notificationHelper != null) {
                    notificationHelper.sendNotification(
                            "Reservation Approved! 🎉",
                            "Your request for " + r.getRoomCode() + " (" + r.getEventTitle() + ") has been approved.",
                            (int) (System.currentTimeMillis() % 100000)
                    );
                }
                break;
            }
        }
    }

    public void rejectReservation(String reservationId, String reason) {
        for (Reservation r : reservations) {
            if (r.getId().equalsIgnoreCase(reservationId)) {
                r.setStatus(ReservationStatus.REJECTED);
                r.setRejectionReason(reason);

                // Sync status update to Firestore
                syncReservationToFirestore(r);

                // Update venue status in Firestore back to Available
                syncVenueStatusToFirestore(r.getRoomCode(), r.getDateString(), r.getTimeSlot(), true);

                // Add Rejection Notification
                NotificationItem notif = new NotificationItem(
                        "notif_" + System.currentTimeMillis(),
                        "Reservation Request Rejected",
                        "Your request for " + r.getRoomCode() + " was rejected. Reason: " + (reason.isEmpty() ? "Schedule conflict" : reason),
                        "Just now",
                        NotificationItem.Type.REJECTION,
                        false,
                        reservationId
                );
                notifications.add(0, notif);

                if (notificationHelper != null) {
                    notificationHelper.sendNotification(
                            "Reservation Request Rejected",
                            "Your request for " + r.getRoomCode() + " was rejected. Reason: " + (reason.isEmpty() ? "Schedule conflict" : reason),
                            (int) (System.currentTimeMillis() % 100000)
                    );
                }
                break;
            }
        }
    }

    public void deleteReservation(String reservationId) {
        for (int i = 0; i < reservations.size(); i++) {
            if (reservations.get(i).getId().equalsIgnoreCase(reservationId)) {
                Reservation r = reservations.get(i);
                syncVenueStatusToFirestore(r.getRoomCode(), r.getDateString(), r.getTimeSlot(), true);
                reservations.remove(i);
                break;
            }
        }
        FirebaseFirestore.getInstance().collection("reservations")
                .document(reservationId)
                .delete();
    }

    public void cancelReservation(String reservationId) {
        for (Reservation r : reservations) {
            if (r.getId().equalsIgnoreCase(reservationId)) {
                r.setStatus(ReservationStatus.CANCELLED);

                // Sync status update to Firestore
                syncReservationToFirestore(r);

                // Update venue status in Firestore back to Available
                syncVenueStatusToFirestore(r.getRoomCode(), r.getDateString(), r.getTimeSlot(), true);

                NotificationItem notif = new NotificationItem(
                        "notif_" + System.currentTimeMillis(),
                        "Reservation Cancelled",
                        "Your request for " + r.getRoomCode() + " (" + r.getEventTitle() + ") was cancelled.",
                        "Just now",
                        NotificationItem.Type.SYSTEM,
                        false,
                        reservationId
                    );
                notifications.add(0, notif);
                break;
            }
        }
    }

    public void modifyReservation(String reservationId, String newTimeSlot, String newDateString, String newRoomCode) {
        for (Reservation r : reservations) {
            if (r.getId().equalsIgnoreCase(reservationId)) {
                r.setTimeSlot(newTimeSlot);
                r.setDateString(newDateString);
                if (newRoomCode != null && !newRoomCode.trim().isEmpty()) {
                    r.setRoomCode(newRoomCode);
                }
                NotificationItem notif = new NotificationItem(
                        "notif_" + System.currentTimeMillis(),
                        "Reservation Schedule Modified",
                        "Admin modified reservation for " + r.getRoomCode() + " to " + newDateString + " (" + newTimeSlot + ").",
                        "Just now",
                        NotificationItem.Type.SYSTEM,
                        false,
                        reservationId
                );
                notifications.add(0, notif);
                break;
            }
        }
    }

    public void modifyReservation(String reservationId, String newTimeSlot, String newDateString) {
        modifyReservation(reservationId, newTimeSlot, newDateString, null);
    }
}
