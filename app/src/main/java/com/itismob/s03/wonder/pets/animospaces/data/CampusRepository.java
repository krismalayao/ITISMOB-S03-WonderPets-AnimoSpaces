package com.itismob.s03.wonder.pets.animospaces.data;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.itismob.s03.wonder.pets.animospaces.R;
import com.itismob.s03.wonder.pets.animospaces.model.Building;
import com.itismob.s03.wonder.pets.animospaces.model.Campus;
import com.itismob.s03.wonder.pets.animospaces.model.Room;
import com.itismob.s03.wonder.pets.animospaces.model.ScheduleSlot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CampusRepository {

    private static CampusRepository instance;
    private final List<Building> buildings = new ArrayList<>();
    private final List<Room> rooms = new ArrayList<>();
    private static boolean hasLoadedFromFirestore = false;

    public interface OnDataLoadedListener {
        void onDataLoaded();
    }
    private OnDataLoadedListener dataLoadedListener;

    public void setDataLoadedListener(OnDataLoadedListener listener) {
        this.dataLoadedListener = listener;
        if (!rooms.isEmpty() && !rooms.get(0).getScheduleSummary().contains("Loading")) {
            listener.onDataLoaded();
        }
    }

    private CampusRepository() {
        initData();
        fetchRoomsFromFirestore();
    }

    public static synchronized CampusRepository getInstance() {
        if (instance == null) {
            instance = new CampusRepository();
        }
        return instance;
    }

    private static List<Integer> generateFloorList(int totalFloors) {
        List<Integer> floorList = new ArrayList<>();
        for (int i = 1; i <= totalFloors; i++) {
            floorList.add(i);
        }
        return floorList;
    }

    private void initData() {
        // --- DLSU MANILA BUILDINGS WITH PRECISE FOOTPRINT COORDINATES ---

        Building laSalle = new Building(
                "bld_lasalle", "St. La Salle Hall", "LS", Campus.DLSU_MANILA,
                14.564450179680232, 120.99379936811474,
                generateFloorList(3),
                "Historic flagship building featuring central administrative offices, chapel, and classical lecture rooms.",
                "Administrative / Academic",
                R.drawable.img_lasalle
        );

        Building stJoseph = new Building(
                "bld_sj", "St. Joseph Hall", "SJ", Campus.DLSU_MANILA,
                14.564927146081555, 120.99252221039674,
                generateFloorList(3),
                "Academic building housing science classrooms, psychology laboratories, and department suites.",
                "Academic / Lab"
                , R.drawable.img_st_joseph
        );

        Building henrySy = new Building(
                "bld_henrysy", "Henry Sy Sr. Hall", "HENRY SY", Campus.DLSU_MANILA,
                14.565019578662369, 120.99309007228446,
                generateFloorList(15),
                "Central Learning Commons, university library, innovation spaces, research centers, and executive offices.",
                "Library / Academic"
                , R.drawable.img_henry_sy
        );

        Building yuchengco = new Building(
                "bld_yuchengco", "Yuchengco Hall", "YUCHENGCO", Campus.DLSU_MANILA,
                14.564235404939012, 120.99322536742815,
                generateFloorList(9),
                "Rizal Auditorium, College of Liberal Arts classrooms, museum, and executive conference suites.",
                "Auditorium / Academic"
                , R.drawable.img_yuchengco
        );

        Building miguel = new Building(
                "bld_miguel", "Miguel Hall", "MIGUEL", Campus.DLSU_MANILA,
                14.565653369407785, 120.99253475321292,
                generateFloorList(4),
                "Humanities classrooms, student organization hubs, and faculty consultation offices.",
                "Academic"
                , R.drawable.img_miguel
        );

        Building velasco = new Building(
                "bld_velasco", "Velasco Hall", "VELASCO", Campus.DLSU_MANILA,
                14.565514854549924, 120.99323292377709,
                generateFloorList(5),
                "Gokongwei College of Engineering (GCOE) building with engineering laboratories, workshops, and classrooms.",
                "Engineering Lab"
                , R.drawable.img_velasco
        );

        Building gokongwei = new Building(
                "bld_gokongwei", "Gokongwei Hall", "GOKONGWEI", Campus.DLSU_MANILA,
                14.566288005734872, 120.9929581914961,
                generateFloorList(4),
                "College of Computer Studies (CCS) headquarters, advanced computer laboratories, and research centers.",
                "Laboratory / Academic"
                , R.drawable.img_gokongwei
        );

        Building mutienMarie = new Building(
                "bld_mutien", "Mutien Marie Hall", "MUTIEN MARIE", Campus.DLSU_MANILA,
                14.565821256806508, 120.99222271549922,
                generateFloorList(12),
                "Modern multi-storey facility featuring state-of-the-art interactive classrooms, offices, and study spaces.",
                "Academic"
                , R.drawable.img_mutien
        );

        Building andrew = new Building(
                "bld_andrew", "Andrew Gonzalez Hall", "ANDREW", Campus.DLSU_MANILA,
                14.567097480223753, 120.992631612683,
                generateFloorList(20),
                "20-storey multi-purpose academic and administrative building housing high-capacity classrooms and multi-media halls.",
                "Academic"
                , R.drawable.img_andrew
        );

        Building razon = new Building(
                "bld_razon", "Enrique M. Razon Sports Complex", "RAZON", Campus.DLSU_MANILA,
                14.566949310739854, 120.99186760330544,
                generateFloorList(10),
                "10-storey sports facility featuring basketball courts, Olympic pool, martial arts gym, and athletic training centers.",
                "Sports Complex"
                , R.drawable.img_razon
        );

        buildings.addAll(Arrays.asList(
                laSalle, stJoseph, henrySy, yuchengco, miguel, velasco, gokongwei, mutienMarie, andrew, razon
        ));

        // Initial fallback rooms
        List<String> standardAmenities = Arrays.asList("Projector", "Aircon", "Whiteboard", "High-speed Wi-Fi");
        rooms.add(new Room("r_a801", "bld_andrew", "Andrew Gonzalez Hall", "A0801", 8, 45, "Classroom", true, "Available - Loading from Firestore...", standardAmenities));
    }

    private void fetchRoomsFromFirestore() {
        FirebaseFirestore.getInstance().collection("venue_status")
                .addSnapshotListener((queryDocumentSnapshots, e) -> {
                    if (e != null) {
                        Log.w("CampusRepository", "Listen failed.", e);
                        return;
                    }
                    if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                        hasLoadedFromFirestore = true;
                        new Thread(() -> {
                            Map<String, Room> roomMap = new HashMap<>();
                            int index = 0;
                            for (DocumentSnapshot doc : queryDocumentSnapshots) {
                                String bNameRaw = doc.getString("Building");
                                if (bNameRaw != null) {
                                    String upperB = bNameRaw.toUpperCase();
                                    if (upperB.contains("SCITECH") || upperB.contains("SCIENCE & TECH") || upperB.contains("STRC")) {
                                        continue;
                                    }
                                }
                                String roomCode = doc.getString("Room");
                                Object availObj = doc.get("Available");
                                boolean isAvailable = true;
                                if (availObj instanceof Boolean) {
                                    isAvailable = (Boolean) availObj;
                                } else if (availObj instanceof String) {
                                    String availStr = ((String) availObj).trim();
                                    isAvailable = availStr.equalsIgnoreCase("TRUE") || availStr.equalsIgnoreCase("YES") || availStr.equalsIgnoreCase("1");
                                }

                                String courseCode = doc.getString("Course Code");
                                boolean hasClass = courseCode != null && !courseCode.trim().isEmpty() && !courseCode.trim().equalsIgnoreCase("NONE");
                                if (hasClass) {
                                    isAvailable = false;
                                }
                                String section = doc.getString("Section");
                                String day = doc.getString("Day");
                                String schedule = doc.getString("Schedule");

                                if (bNameRaw == null) bNameRaw = "Andrew Gonzalez Hall";
                                if (roomCode == null) roomCode = "A101";

                                BuildingInfo bInfo = mapBuilding(bNameRaw);
                                int floor = parseFloorLevel(roomCode);
                                String roomKey = bInfo.id + "_" + roomCode.trim().toUpperCase();

                                ScheduleSlot slot = new ScheduleSlot(day, schedule, courseCode, section, isAvailable);

                                Room existing = roomMap.get(roomKey);
                                if (existing == null) {
                                    List<String> amenities = Arrays.asList("Projector", "Aircon", "Whiteboard", "Wi-Fi");
                                    List<ScheduleSlot> slots = new ArrayList<>();
                                    slots.add(slot);

                                    String scheduleSummary;
                                    if (courseCode == null || courseCode.trim().equalsIgnoreCase("NONE") || courseCode.trim().isEmpty()) {
                                        scheduleSummary = "Available" + (day != null && !day.trim().equalsIgnoreCase("NONE") && !day.trim().isEmpty() ? " on " + day.trim() : "") + (schedule != null && !schedule.trim().equalsIgnoreCase("NONE") && !schedule.trim().isEmpty() ? " @ " + schedule.trim() : "");
                                    } else {
                                        scheduleSummary = courseCode.trim() 
                                                + (section != null && !section.trim().equalsIgnoreCase("NONE") && !section.trim().isEmpty() ? " (" + section.trim() + ")" : "") 
                                                + (day != null && !day.trim().equalsIgnoreCase("NONE") && !day.trim().isEmpty() ? " on " + day.trim() : "") 
                                                + (schedule != null && !schedule.trim().equalsIgnoreCase("NONE") && !schedule.trim().isEmpty() ? " @ " + schedule.trim() : "");
                                    }

                                    Room room = new Room(
                                            "r_fs_" + (++index),
                                            bInfo.id,
                                            bInfo.name,
                                            roomCode.trim(),
                                            floor,
                                            40,
                                            "Classroom",
                                            isAvailable,
                                            scheduleSummary,
                                            amenities,
                                            slots
                                    );
                                    roomMap.put(roomKey, room);
                                } else {
                                    existing.getScheduleSlots().add(slot);
                                    if (isAvailable) {
                                        existing.setAvailable(true);
                                    }
                                }
                            }

                            List<Room> firestoreRooms = new ArrayList<>(roomMap.values());
                            if (!firestoreRooms.isEmpty()) {
                                for (Building b : buildings) {
                                    List<Integer> floorsForBuilding = new ArrayList<>();
                                    for (Room r : firestoreRooms) {
                                        if (r.getBuildingId().equalsIgnoreCase(b.getId())) {
                                            if (!floorsForBuilding.contains(r.getFloorLevel())) {
                                                floorsForBuilding.add(r.getFloorLevel());
                                            }
                                        }
                                    }
                                    Collections.sort(floorsForBuilding);
                                    if (!floorsForBuilding.isEmpty()) {
                                        b.setAvailableFloors(floorsForBuilding);
                                    }
                                }

                                new Handler(Looper.getMainLooper()).post(() -> {
                                    rooms.clear();
                                    rooms.addAll(firestoreRooms);
                                    ReservationRepository.getInstance().refreshAllSlotAvailabilities();
                                    Log.d("CampusRepository", "Real-time sync: Loaded " + firestoreRooms.size() + " rooms from Firestore.");
                                    if (dataLoadedListener != null) {
                                        dataLoadedListener.onDataLoaded();
                                    }
                                });
                            }
                        }).start();
                    }
                });
    }

    private static class BuildingInfo {
        String id;
        String name;
        BuildingInfo(String id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    private BuildingInfo mapBuilding(String rawName) {
        if (rawName == null) return new BuildingInfo("bld_andrew", "Andrew Gonzalez Hall");
        String upper = rawName.toUpperCase().trim();
        
        String id = "bld_custom_" + upper.replaceAll("[^A-Z0-9]", "_").toLowerCase();
        String name = rawName.trim();

        if (upper.contains("ANDREW") || upper.contains("AG")) {
            return new BuildingInfo("bld_andrew", "Andrew Gonzalez Hall");
        } else if (upper.contains("JOSEPH") || upper.equals("SJ")) {
            return new BuildingInfo("bld_sj", "St. Joseph Hall");
        } else if (upper.contains("HENRY") || upper.contains("HS") || upper.contains("SY")) {
            return new BuildingInfo("bld_henrysy", "Henry Sy Sr. Hall");
        } else if (upper.contains("YUCHENGCO") || upper.contains("YUCHENCO") || upper.contains("YC")) {
            return new BuildingInfo("bld_yuchengco", "Yuchengco Hall");
        } else if (upper.contains("MIGUEL") || upper.equals("M")) {
            return new BuildingInfo("bld_miguel", "Miguel Hall");
        } else if (upper.contains("VELASCO") || upper.equals("V")) {
            return new BuildingInfo("bld_velasco", "Velasco Hall");
        } else if (upper.contains("GOKONGWEI") || upper.contains("GOKG") || upper.contains("CCS")) {
            return new BuildingInfo("bld_gokongwei", "Gokongwei Hall");
        } else if (upper.contains("MUTIEN") || upper.contains("MARIE")) {
            return new BuildingInfo("bld_mutien", "Mutien Marie Hall");
        } else if (upper.contains("LASALLE") || upper.contains("LA SALLE") || upper.equals("LS")) {
            return new BuildingInfo("bld_lasalle", "St. La Salle Hall");
        } else if (upper.contains("RAZON") || upper.contains("SPORTS")) {
            return new BuildingInfo("bld_razon", "Enrique M. Razon Sports Complex");
        }

        // Check if building already exists in buildings list
        for (Building b : buildings) {
            if (b.getName().equalsIgnoreCase(name) || b.getId().equals(id)) {
                return new BuildingInfo(b.getId(), b.getName());
            }
        }

        // Dynamically create and register new building on the fly
        Building newBld = new Building(
                id,
                name,
                name.length() > 6 ? name.substring(0, 6).toUpperCase() : name.toUpperCase(),
                Campus.DLSU_MANILA,
                14.5650, 120.9930,
                generateFloorList(10),
                "Imported building from Firestore: " + name,
                "Academic"
        );
        buildings.add(newBld);

        return new BuildingInfo(id, name);
    }

    private int parseFloorLevel(String roomCode) {
        if (roomCode == null || roomCode.isEmpty()) return 1;
        String digits = roomCode.replaceAll("\\D+", "");
        if (digits.length() >= 3) {
            try {
                if (digits.length() == 4) {
                    return Integer.parseInt(digits.substring(0, 2));
                } else {
                    return Integer.parseInt(digits.substring(0, 1));
                }
            } catch (NumberFormatException e) {
                return 1;
            }
        }
        return 1;
    }

    public List<Building> getAllBuildings() {
        return new ArrayList<>(buildings);
    }

    public Building getBuildingById(String buildingId) {
        for (Building b : buildings) {
            if (b.getId().equalsIgnoreCase(buildingId)) {
                return b;
            }
        }
        return null;
    }

    public List<Room> getRoomsForBuildingAndFloor(String buildingId, int floorLevel) {
        List<Room> result = new ArrayList<>();
        for (Room r : rooms) {
            if (r.getBuildingId().equalsIgnoreCase(buildingId) && r.getFloorLevel() == floorLevel) {
                result.add(r);
            }
        }
        return result;
    }

    public List<Room> getRoomsForBuilding(String buildingId) {
        List<Room> result = new ArrayList<>();
        for (Room r : rooms) {
            if (r.getBuildingId().equalsIgnoreCase(buildingId)) {
                result.add(r);
            }
        }
        return result;
    }

    public int getAvailableRoomsCount(String buildingId) {
        int count = 0;
        for (Room r : rooms) {
            if (r.getBuildingId().equalsIgnoreCase(buildingId) && r.isAvailable()) {
                count++;
            }
        }
        return count;
    }

    public List<Building> searchBuildings(String query) {
        return searchBuildings(query, "All");
    }

    public List<Building> searchBuildings(String query, String categoryFilter) {
        String q = (query == null) ? "" : query.toLowerCase().trim();
        String cat = (categoryFilter == null) ? "All" : categoryFilter.trim();

        List<Building> result = new ArrayList<>();
        for (Building b : buildings) {
            boolean matchesCategory = true;
            if (!cat.equalsIgnoreCase("All") && !cat.isEmpty()) {
                String buildingCat = b.getCategory().toLowerCase();
                String filterCat = cat.toLowerCase();
                matchesCategory = buildingCat.contains(filterCat) ||
                        (filterCat.contains("lab") && buildingCat.contains("lab")) ||
                        (filterCat.contains("academic") && buildingCat.contains("academic")) ||
                        (filterCat.contains("library") && buildingCat.contains("library")) ||
                        (filterCat.contains("sports") && buildingCat.contains("sports")) ||
                        (filterCat.contains("auditorium") && buildingCat.contains("auditorium"));
            }

            if (!matchesCategory) continue;

            if (q.isEmpty()) {
                result.add(b);
                continue;
            }

            boolean matchesText = b.getName().toLowerCase().contains(q) ||
                    b.getCode().toLowerCase().contains(q) ||
                    b.getCategory().toLowerCase().contains(q) ||
                    b.getDescription().toLowerCase().contains(q);

            if (!matchesText) {
                for (Room r : getRoomsForBuilding(b.getId())) {
                    if (r.getRoomCode().toLowerCase().contains(q) ||
                        r.getRoomCode().toLowerCase().contains(q) ||
                        r.getRoomType().toLowerCase().contains(q) ||
                        r.getScheduleSummary().toLowerCase().contains(q)) {
                        matchesText = true;
                        break;
                    }
                    if (r.getAmenities() != null) {
                        for (String am : r.getAmenities()) {
                            if (am.toLowerCase().contains(q)) {
                                matchesText = true;
                                break;
                            }
                        }
                    }
                    if (matchesText) break;
                }
            }

            if (matchesText) {
                result.add(b);
            }
        }
        return result;
    }

    public String getMatchingRoomHighlight(Building building, String query) {
        if (query == null || query.trim().isEmpty() || building == null) {
            return null;
        }
        String q = query.toLowerCase().trim();
        for (Room r : getRoomsForBuilding(building.getId())) {
            if (r.getRoomCode().toLowerCase().contains(q)) {
                return "Matches Room " + r.getRoomCode() + " (" + r.getRoomType() + ")";
            }
            if (r.getRoomType().toLowerCase().contains(q)) {
                return "Matches Room Type: " + r.getRoomType() + " (" + r.getRoomCode() + ")";
            }
            if (r.getAmenities() != null) {
                for (String am : r.getAmenities()) {
                    if (am.toLowerCase().contains(q)) {
                        return "Matches Amenity: " + am + " in " + r.getRoomCode();
                    }
                }
            }
        }
        return null;
    }
}
