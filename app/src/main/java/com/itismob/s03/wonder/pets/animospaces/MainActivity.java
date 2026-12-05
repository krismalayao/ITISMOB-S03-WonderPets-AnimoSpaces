package com.itismob.s03.wonder.pets.animospaces;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.CalendarView;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.itismob.s03.wonder.pets.animospaces.data.CampusRepository;
import com.itismob.s03.wonder.pets.animospaces.data.ReservationRepository;
import com.itismob.s03.wonder.pets.animospaces.data.UserManager;
import com.itismob.s03.wonder.pets.animospaces.map.MapboxManager;
import com.itismob.s03.wonder.pets.animospaces.model.Building;
import com.itismob.s03.wonder.pets.animospaces.model.Campus;
import com.itismob.s03.wonder.pets.animospaces.model.Reservation;
import com.itismob.s03.wonder.pets.animospaces.model.ReservationStatus;
import com.itismob.s03.wonder.pets.animospaces.model.Room;
import com.itismob.s03.wonder.pets.animospaces.model.ScheduleSlot;
import com.itismob.s03.wonder.pets.animospaces.model.UserRole;
import com.itismob.s03.wonder.pets.animospaces.ui.admin.AdminActivity;
import com.itismob.s03.wonder.pets.animospaces.ui.adapter.BuildingAdapter;
import com.itismob.s03.wonder.pets.animospaces.ui.adapter.BuildingSearchAdapter;
import com.itismob.s03.wonder.pets.animospaces.ui.adapter.FloorAdapter;
import com.itismob.s03.wonder.pets.animospaces.ui.adapter.RoomAdapter;
import com.itismob.s03.wonder.pets.animospaces.ui.adapter.ScheduleSlotAdapter;
import com.itismob.s03.wonder.pets.animospaces.util.BottomNavHelper;
import com.mapbox.maps.MapView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private MapView mapView;
    private MapboxManager mapboxManager;
    private final Campus campus = Campus.DLSU_MANILA;

    private BuildingAdapter buildingAdapter;
    private BuildingSearchAdapter buildingSearchAdapter;
    private FloorAdapter mainFloorAdapter;
    private Building selectedBuilding;

    private CampusRepository campusRepository;
    private ReservationRepository reservationRepository;

    private EditText etSearch;
    private ImageView btnClearSearch;
    private ChipGroup chipGroupSearchCategory;

    private LinearLayout layoutSearchResultsPanel;
    private TextView tvSearchResultsCount;
    private MaterialButton btnToggleMapView;
    private RecyclerView rvSearchResultsCards;
    private TextView tvEmptySearchResults;

    private RecyclerView rvBuildingChips;
    private View includeFloorSelector;
    private RecyclerView rvVerticalFloorSelector;
    private FloatingActionButton fabRecenter;
    private MaterialButton btnAdminPortal;

    private String currentCategoryFilter = "All";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        campusRepository = CampusRepository.getInstance();
        campusRepository.setDataLoadedListener(this::updateBuildingsForCampus);
        reservationRepository = ReservationRepository.getInstance();
        reservationRepository.initNotificationHelper(this);

        initViews();
        setupSearch();
        setupBuildingChips();
        setupFloorSelector();
        setupMap();
        BottomNavHelper.setupBottomNav(this, 1); // Highlight Map Tab (Index 1)
        updateAdminButtonVisibility();
    }

    private void initViews() {
        mapView = findViewById(R.id.map_view);
        etSearch = findViewById(R.id.et_search);
        btnClearSearch = findViewById(R.id.btn_clear_search);
        chipGroupSearchCategory = findViewById(R.id.chip_group_search_category);

        layoutSearchResultsPanel = findViewById(R.id.layout_search_results_panel);
        tvSearchResultsCount = findViewById(R.id.tv_search_results_count);
        btnToggleMapView = findViewById(R.id.btn_toggle_map_view);
        rvSearchResultsCards = findViewById(R.id.rv_search_results_cards);
        tvEmptySearchResults = findViewById(R.id.tv_empty_search_results);

        rvBuildingChips = findViewById(R.id.rv_building_chips);
        includeFloorSelector = findViewById(R.id.include_floor_selector);
        rvVerticalFloorSelector = findViewById(R.id.rv_vertical_floor_selector);
        fabRecenter = findViewById(R.id.fab_recenter);

        btnAdminPortal = findViewById(R.id.btn_admin_portal);

        fabRecenter.setOnClickListener(v -> {
            if (mapboxManager != null) {
                mapboxManager.moveCameraToCampus(campus);
            }
        });

        if (btnAdminPortal != null) {
            btnAdminPortal.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, AdminActivity.class)));
        }

        if (btnToggleMapView != null) {
            btnToggleMapView.setOnClickListener(v -> {
                if (layoutSearchResultsPanel != null) {
                    layoutSearchResultsPanel.setVisibility(View.GONE);
                }
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavHelper.setupBottomNav(this, 1);
        updateAdminButtonVisibility();
        if (mapboxManager != null) {
            updateBuildingsForCampus();
        }
    }

    private void updateAdminButtonVisibility() {
        UserManager user = UserManager.getInstance();
        boolean isAdmin = user.isAdmin();

        if (btnAdminPortal != null) {
            btnAdminPortal.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
        }
    }

    private void setupMap() {
        mapboxManager = new MapboxManager(mapView, this);
        mapboxManager.moveCameraToCampus(campus);
        updateBuildingsForCampus();

        mapboxManager.setOnBuildingClickListener(building -> selectBuilding(building, true));
    }

    private void updateBuildingsForCampus() {
        List<Building> buildings = campusRepository.getAllBuildings();
        if (buildingAdapter != null) {
            buildingAdapter.setBuildings(buildings);
        }
        if (mapboxManager != null) {
            mapboxManager.displayBuildingMarkers(buildings);
        }
    }

    private void setupBuildingChips() {
        rvBuildingChips.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        buildingAdapter = new BuildingAdapter(building -> selectBuilding(building, true));
        rvBuildingChips.setAdapter(buildingAdapter);

        // Search Cards Adapter setup
        rvSearchResultsCards.setLayoutManager(new LinearLayoutManager(this));
        buildingSearchAdapter = new BuildingSearchAdapter(new BuildingSearchAdapter.OnBuildingSearchActionListener() {
            @Override
            public void onShowOnMap(Building building) {
                if (layoutSearchResultsPanel != null) {
                    layoutSearchResultsPanel.setVisibility(View.GONE);
                }
                selectBuilding(building, false);
            }

            @Override
            public void onExploreRooms(Building building) {
                selectBuilding(building, true);
            }
        });
        rvSearchResultsCards.setAdapter(buildingSearchAdapter);
    }

    private void setupFloorSelector() {
        mainFloorAdapter = new FloorAdapter(floorNumber -> {
            if (selectedBuilding != null) {
                showBuildingDetailsBottomSheet(selectedBuilding, floorNumber);
            }
        });
        rvVerticalFloorSelector.setAdapter(mainFloorAdapter);
        hideFloorSelector();
    }

    private void hideFloorSelector() {
        includeFloorSelector.setVisibility(View.GONE);
    }

    private void showFloorSelectorForBuilding(Building building) {
        if (building.getAvailableFloors() != null && !building.getAvailableFloors().isEmpty()) {
            includeFloorSelector.setVisibility(View.VISIBLE);
            mainFloorAdapter.setFloors(building.getAvailableFloors());
        } else {
            hideFloorSelector();
        }
    }

    private void selectBuilding(Building building, boolean openBottomSheet) {
        this.selectedBuilding = building;
        buildingAdapter.selectBuilding(building);
        showFloorSelectorForBuilding(building);

        if (mapboxManager != null) {
            mapboxManager.moveCameraToBuilding(building);
        }

        if (openBottomSheet) {
            int defaultFloor = (building.getAvailableFloors() != null && !building.getAvailableFloors().isEmpty())
                    ? building.getAvailableFloors().get(0) : 1;
            showBuildingDetailsBottomSheet(building, defaultFloor);
        }
    }

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString().trim();
                if (btnClearSearch != null) {
                    btnClearSearch.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
                }
                performSearch(query);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        if (btnClearSearch != null) {
            btnClearSearch.setOnClickListener(v -> {
                etSearch.setText("");
                performSearch("");
            });
        }

        if (chipGroupSearchCategory != null) {
            chipGroupSearchCategory.setOnCheckedStateChangeListener((group, checkedIds) -> {
                if (checkedIds.isEmpty()) {
                    currentCategoryFilter = "All";
                } else {
                    int checkedId = checkedIds.get(0);
                    if (checkedId == R.id.chip_cat_academic) {
                        currentCategoryFilter = "Academic";
                    } else if (checkedId == R.id.chip_cat_lab) {
                        currentCategoryFilter = "Laboratory";
                    } else if (checkedId == R.id.chip_cat_library) {
                        currentCategoryFilter = "Library";
                    } else if (checkedId == R.id.chip_cat_auditorium) {
                        currentCategoryFilter = "Auditorium";
                    } else if (checkedId == R.id.chip_cat_sports) {
                        currentCategoryFilter = "Sports";
                    } else {
                        currentCategoryFilter = "All";
                    }
                }
                performSearch(etSearch.getText().toString().trim());
            });
        }
    }

    private void performSearch(String query) {
        List<Building> filtered = campusRepository.searchBuildings(query, currentCategoryFilter);

        buildingAdapter.setBuildings(filtered);
        buildingSearchAdapter.setBuildings(filtered, query);

        if (mapboxManager != null) {
            mapboxManager.displayBuildingMarkers(filtered);
        }

        boolean isActiveSearch = !query.isEmpty() || !currentCategoryFilter.equalsIgnoreCase("All");

        if (layoutSearchResultsPanel != null) {
            if (isActiveSearch) {
                layoutSearchResultsPanel.setVisibility(View.VISIBLE);
                if (tvSearchResultsCount != null) {
                    String catText = currentCategoryFilter.equalsIgnoreCase("All") ? "" : " in " + currentCategoryFilter;
                    tvSearchResultsCount.setText("Found " + filtered.size() + " space(s)" + catText);
                }
                if (filtered.isEmpty()) {
                    rvSearchResultsCards.setVisibility(View.GONE);
                    if (tvEmptySearchResults != null) tvEmptySearchResults.setVisibility(View.VISIBLE);
                } else {
                    rvSearchResultsCards.setVisibility(View.VISIBLE);
                    if (tvEmptySearchResults != null) tvEmptySearchResults.setVisibility(View.GONE);
                }
            } else {
                layoutSearchResultsPanel.setVisibility(View.GONE);
            }
        }
    }

    private void showBuildingDetailsBottomSheet(Building building, int initialFloor) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View dialogView = getLayoutInflater().inflate(R.layout.layout_room_details_bottom_sheet, null);
        dialog.setContentView(dialogView);

        ImageView ivBuildingImage = dialogView.findViewById(R.id.iv_bs_building_image);
        TextView tvName = dialogView.findViewById(R.id.tv_bs_building_name);
        TextView tvCode = dialogView.findViewById(R.id.tv_bs_building_code);
        TextView tvDescription = dialogView.findViewById(R.id.tv_bs_building_description);
        RecyclerView rvFloors = dialogView.findViewById(R.id.rv_floor_selector);
        ChipGroup chipGroupAvailability = dialogView.findViewById(R.id.chip_group_availability);
        RecyclerView rvRooms = dialogView.findViewById(R.id.rv_rooms);
        TextView tvEmptyRooms = dialogView.findViewById(R.id.tv_empty_rooms);

        if (ivBuildingImage != null) {
            ivBuildingImage.setImageResource(building.getImageResId());
        }
        tvName.setText(building.getName());
        tvCode.setText(building.getCode());
        tvDescription.setText(building.getDescription());

        // Floor selector inside bottom sheet
        FloorAdapter bsFloorAdapter = new FloorAdapter(floorNumber -> {
            loadRoomsForBottomSheet(building.getId(), floorNumber, chipGroupAvailability.getCheckedChipId(), rvRooms, tvEmptyRooms);
        });
        rvFloors.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvFloors.setAdapter(bsFloorAdapter);
        bsFloorAdapter.setFloors(building.getAvailableFloors());

        // Room adapter
        RoomAdapter roomAdapter = new RoomAdapter(room -> {
            dialog.dismiss();
            showRoomScheduleDialog(building, bsFloorAdapter.getSelectedFloor(), room);
        });
        rvRooms.setLayoutManager(new LinearLayoutManager(this));
        rvRooms.setAdapter(roomAdapter);

        chipGroupAvailability.setOnCheckedStateChangeListener((group, checkedIds) -> {
            int checkedId = checkedIds.isEmpty() ? R.id.chip_filter_all : checkedIds.get(0);
            int currentFloor = bsFloorAdapter.getSelectedFloor();
            loadRoomsForBottomSheet(building.getId(), currentFloor, checkedId, rvRooms, tvEmptyRooms);
        });

        loadRoomsForBottomSheet(building.getId(), initialFloor, R.id.chip_filter_all, rvRooms, tvEmptyRooms);

        dialog.show();
    }

    private void loadRoomsForBottomSheet(String buildingId, int floorLevel, int filterChipId, RecyclerView rvRooms, TextView tvEmptyRooms) {
        List<Room> allRooms = campusRepository.getRoomsForBuildingAndFloor(buildingId, floorLevel);
        List<Room> filtered = new ArrayList<>();

        for (Room r : allRooms) {
            if (filterChipId == R.id.chip_filter_available) {
                if (r.isAvailable()) filtered.add(r);
            } else if (filterChipId == R.id.chip_filter_reserved) {
                if (!r.isAvailable()) filtered.add(r);
            } else {
                filtered.add(r);
            }
        }

        // Sort sequentially by room code
        filtered.sort((r1, r2) -> r1.getRoomCode().compareToIgnoreCase(r2.getRoomCode()));

        RoomAdapter adapter = (RoomAdapter) rvRooms.getAdapter();
        if (adapter != null) {
            adapter.setRooms(filtered);
        }

        if (filtered.isEmpty()) {
            rvRooms.setVisibility(View.GONE);
            tvEmptyRooms.setVisibility(View.VISIBLE);
        } else {
            rvRooms.setVisibility(View.VISIBLE);
            tvEmptyRooms.setVisibility(View.GONE);
        }
    }

    private void showReservationFormDialog(Room room, String prefillDate, String prefillTime) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.layout_reservation_form, null);
        dialog.setContentView(view);

        TextView tvTitle = view.findViewById(R.id.tv_form_title);
        TextView tvRoleBadge = view.findViewById(R.id.tv_form_role_badge);
        EditText etTitle = view.findViewById(R.id.et_event_title);
        EditText etPurpose = view.findViewById(R.id.et_event_purpose);
        EditText etDate = view.findViewById(R.id.et_date);
        EditText etTimeSlot = view.findViewById(R.id.et_time_slot);
        EditText etAttendees = view.findViewById(R.id.et_attendees);
        MaterialButton btnSubmit = view.findViewById(R.id.btn_submit_request);
        ImageButton btnBack = view.findViewById(R.id.btn_form_back_x);

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                dialog.dismiss();
                Building b = CampusRepository.getInstance().getBuildingById(room.getBuildingId());
                if (b != null) {
                    showRoomScheduleDialog(b, room.getFloorLevel(), room);
                }
            });
        }

        // Date Picker with past-date blocking
        Calendar calendar = Calendar.getInstance();
        etDate.setFocusable(false);
        etDate.setClickable(true);
        etDate.setOnClickListener(v -> {
            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    this,
                    (view1, year, month, dayOfMonth) -> {
                        Calendar selectedCalendar = Calendar.getInstance();
                        selectedCalendar.set(year, month, dayOfMonth);
                        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
                        etDate.setText(sdf.format(selectedCalendar.getTime()));
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            );
            datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis());
            datePickerDialog.show();
        });

        // Time Picker in AM/PM format (Start & End Time Range)
        etTimeSlot.setFocusable(false);
        etTimeSlot.setClickable(true);
        etTimeSlot.setOnClickListener(v -> {
            Calendar currentTime = Calendar.getInstance();
            TimePickerDialog startTimePicker = new TimePickerDialog(
                    this,
                    (view2, startHour, startMinute) -> {
                        TimePickerDialog endTimePicker = new TimePickerDialog(
                                this,
                                (view3, endHour, endMinute) -> {
                                    String startFormatted = formatAmPm(startHour, startMinute);
                                    String endFormatted = formatAmPm(endHour, endMinute);
                                    etTimeSlot.setText(startFormatted + " - " + endFormatted);
                                },
                                startHour,
                                startMinute,
                                false
                        );
                        endTimePicker.setTitle("Select End Time");
                        endTimePicker.show();
                    },
                    currentTime.get(Calendar.HOUR_OF_DAY),
                    currentTime.get(Calendar.MINUTE),
                    false
            );
            startTimePicker.setTitle("Select Start Time");
            startTimePicker.show();
        });

        UserRole activeRole = UserManager.getInstance().getUserRole();
        tvTitle.setText("Reserve " + room.getRoomCode() + " (" + room.getBuildingName() + ")");
        tvRoleBadge.setText("Submitting as: " + UserManager.getInstance().getName() + " (" + (activeRole != null ? activeRole.getDisplayName() : "Org/Faculty") + ")");

        if (prefillDate != null && !prefillDate.isEmpty()) {
            etDate.setText(resolveToCalendarDate(prefillDate));
        }
        if (prefillTime != null && !prefillTime.isEmpty()) {
            etTimeSlot.setText(convert24hRangeToAmPm(prefillTime));
        }

        btnSubmit.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String purpose = etPurpose.getText().toString().trim();
            String date = etDate.getText().toString().trim();
            String time = etTimeSlot.getText().toString().trim();
            int count = 30;
            try {
                count = Integer.parseInt(etAttendees.getText().toString().trim());
            } catch (Exception ignored) {}

            if (title.isEmpty() || purpose.isEmpty()) {
                Toast.makeText(this, "Please enter event title and purpose.", Toast.LENGTH_SHORT).show();
                return;
            }

            Reservation conflict = reservationRepository.findConflictingReservation(room.getRoomCode(), date, time);
            if (conflict != null) {
                Toast.makeText(this, "⚠️ Schedule Conflict! " + room.getRoomCode() + " is already reserved (" + conflict.getTimeSlot() + ") for \"" + conflict.getEventTitle() + "\". Please select a non-overlapping time.", Toast.LENGTH_LONG).show();
                return;
            }

            reservationRepository.submitReservation(
                    room,
                    UserManager.getInstance().getName(),
                    UserManager.getInstance().getUserRole(),
                    title,
                    purpose,
                    date,
                    time,
                    count
            );

            dialog.dismiss();

            Toast.makeText(this, "Reservation request submitted for " + room.getRoomCode() + "! Awaiting Admin approval.", Toast.LENGTH_LONG).show();
        });

        dialog.show();
    }

    private void showRoomScheduleDialog(Building building, int floorLevel, Room room) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View dialogView = getLayoutInflater().inflate(R.layout.layout_room_schedule_dialog, null);
        dialog.setContentView(dialogView);

        TextView tvTitle = dialogView.findViewById(R.id.tv_dialog_room_title);
        TextView tvSubtitle = dialogView.findViewById(R.id.tv_dialog_building_subtitle);
        RecyclerView rvSlots = dialogView.findViewById(R.id.rv_schedule_slots);
        ImageButton btnClose = dialogView.findViewById(R.id.btn_schedule_close_x);
        MaterialButton btnReserve = dialogView.findViewById(R.id.btn_schedule_reserve);

        tvTitle.setText("Room " + room.getRoomCode() + " (" + room.getRoomType() + ")");
        tvSubtitle.setText(room.getBuildingName());

        rvSlots.setLayoutManager(new LinearLayoutManager(this));
        ScheduleSlotAdapter slotAdapter = new ScheduleSlotAdapter();
        slotAdapter.setRoomCode(room.getRoomCode());
        rvSlots.setAdapter(slotAdapter);

        Calendar initialCal = Calendar.getInstance();
        SimpleDateFormat initialSdf = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
        String initialDateStr = initialSdf.format(initialCal.getTime());
        slotAdapter.setSelectedDate(initialDateStr);

        slotAdapter.setSlots(room.getScheduleSlots());

        CalendarView calendarView = dialogView.findViewById(R.id.calendar_view);
        if (calendarView != null) {
            calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
                Calendar cal = Calendar.getInstance();
                cal.set(year, month, dayOfMonth);
                SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
                slotAdapter.setSelectedDate(sdf.format(cal.getTime()));
                slotAdapter.filterByDate(year, month, dayOfMonth);
            });
        }

        btnClose.setOnClickListener(v -> {
            dialog.dismiss();
            showBuildingDetailsBottomSheet(building, floorLevel);
        });

        MaterialButton btnClear = dialogView.findViewById(R.id.btn_schedule_clear);
        if (btnClear != null) {
            btnClear.setOnClickListener(v -> slotAdapter.clearAllSelections());
        }

        slotAdapter.setOnSelectionChangedListener(count -> {
            btnReserve.setText("Proceed to Reserve (" + count + ")");
        });
        btnReserve.setText("Proceed to Reserve (0)");

        boolean canReserve = UserManager.getInstance().canReserve();
        if (canReserve) {
            btnReserve.setVisibility(View.VISIBLE);
            if (btnClear != null) btnClear.setVisibility(View.VISIBLE);
            btnReserve.setOnClickListener(v -> {
                List<ScheduleSlot> selected = slotAdapter.getSelectedSlots();
                if (selected.isEmpty()) {
                    Toast.makeText(this, "Please select at least one available time slot.", Toast.LENGTH_SHORT).show();
                    return;
                }

                String chosenDate = slotAdapter.getSelectedDateString();
                if (chosenDate == null || chosenDate.isEmpty()) {
                    chosenDate = selected.get(0).getDateFormatted();
                }
                String combinedTime = combineSelectedSlotsTime(selected);

                dialog.dismiss();
                showReservationFormDialog(room, chosenDate, combinedTime);
            });
        } else {
            btnReserve.setVisibility(View.GONE);
            if (btnClear != null) btnClear.setVisibility(View.GONE);
        }

        dialog.show();
    }

    private String formatAmPm(int hour, int minute) {
        String amPm = hour >= 12 ? "PM" : "AM";
        int h = hour % 12;
        if (h == 0) h = 12;
        String m = minute < 10 ? "0" + minute : String.valueOf(minute);
        return h + ":" + m + " " + amPm;
    }

    public static String convert24hRangeToAmPm(String timeRange) {
        if (timeRange == null || timeRange.trim().isEmpty()) return "";
        if (timeRange.contains(",")) {
            String[] ranges = timeRange.split(",");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < ranges.length; i++) {
                sb.append(convertSingleRangeToAmPm(ranges[i].trim()));
                if (i < ranges.length - 1) {
                    sb.append(", ");
                }
            }
            return sb.toString();
        }
        return convertSingleRangeToAmPm(timeRange);
    }

    private static String convertSingleRangeToAmPm(String singleRange) {
        if (singleRange == null || singleRange.trim().isEmpty()) return "";
        String[] parts = singleRange.split("-");
        if (parts.length < 2) return singleRange;
        String startStr = formatSingle24ToAmPm(parts[0].trim());
        String endStr = formatSingle24ToAmPm(parts[1].trim());
        if (startStr.isEmpty() || endStr.isEmpty()) return singleRange;
        return startStr + " - " + endStr;
    }

    private static String formatSingle24ToAmPm(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        if (raw.contains(":")) return raw;
        try {
            int val = Integer.parseInt(raw.trim());
            int hour = val / 100;
            int minute = val % 100;
            String amPm = hour >= 12 ? "PM" : "AM";
            int h = hour % 12;
            if (h == 0) h = 12;
            String m = minute < 10 ? "0" + minute : String.valueOf(minute);
            return h + ":" + m + " " + amPm;
        } catch (Exception e) {
            return raw;
        }
    }

    public static String combineSelectedSlotsTime(List<ScheduleSlot> selectedSlots) {
        if (selectedSlots == null || selectedSlots.isEmpty()) return "";
        if (selectedSlots.size() == 1) {
            return convert24hRangeToAmPm(selectedSlots.get(0).getSchedule());
        }

        int earliestStart = Integer.MAX_VALUE;
        int latestEnd = Integer.MIN_VALUE;

        for (ScheduleSlot s : selectedSlots) {
            String sched = s.getSchedule();
            if (sched == null) continue;
            int[] range = parseTimeRangeForCombining(sched);
            if (range != null) {
                if (range[0] < earliestStart) earliestStart = range[0];
                if (range[1] > latestEnd) latestEnd = range[1];
            }
        }

        if (earliestStart == Integer.MAX_VALUE || latestEnd == Integer.MIN_VALUE) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < selectedSlots.size(); i++) {
                sb.append(convert24hRangeToAmPm(selectedSlots.get(i).getSchedule()));
                if (i < selectedSlots.size() - 1) sb.append(", ");
            }
            return sb.toString();
        }

        return formatMinutesToAmPm(earliestStart) + " - " + formatMinutesToAmPm(latestEnd);
    }

    private static int[] parseTimeRangeForCombining(String rangeStr) {
        if (rangeStr == null) return null;
        String clean = rangeStr.trim();
        if (clean.contains(",")) {
            String[] parts = clean.split(",");
            int[] first = parseTimeRangeForCombining(parts[0].trim());
            int[] last = parseTimeRangeForCombining(parts[parts.length - 1].trim());
            if (first != null && last != null) {
                return new int[]{first[0], last[1]};
            }
        }
        String[] subParts = clean.split("-");
        if (subParts.length < 2) return null;
        int start = parseSingleTimeForCombining(subParts[0].trim());
        int end = parseSingleTimeForCombining(subParts[1].trim());
        if (start < 0 || end < 0) return null;
        if (end <= start) end += 12 * 60;
        return new int[]{start, end};
    }

    private static int parseSingleTimeForCombining(String timeStr) {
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

    private static String formatMinutesToAmPm(int totalMinutes) {
        int hour24 = (totalMinutes / 60) % 24;
        int minute = totalMinutes % 60;
        String amPm = hour24 >= 12 ? "PM" : "AM";
        int h = hour24 % 12;
        if (h == 0) h = 12;
        String m = minute < 10 ? "0" + minute : String.valueOf(minute);
        return h + ":" + m + " " + amPm;
    }

    public static String resolveToCalendarDate(String inputDateOrDay) {
        if (inputDateOrDay == null || inputDateOrDay.trim().isEmpty() || inputDateOrDay.equalsIgnoreCase("NONE")) {
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
            return sdf.format(new Date());
        }
        String clean = inputDateOrDay.trim();
        if (clean.matches(".*\\d{4}.*")) {
            return clean;
        }

        try {
            Calendar cal = Calendar.getInstance();
            int targetDayOfWeek = -1;
            String d = clean.toLowerCase();
            if (d.contains("monday")) targetDayOfWeek = Calendar.MONDAY;
            else if (d.contains("tuesday")) targetDayOfWeek = Calendar.TUESDAY;
            else if (d.contains("wednesday")) targetDayOfWeek = Calendar.WEDNESDAY;
            else if (d.contains("thursday")) targetDayOfWeek = Calendar.THURSDAY;
            else if (d.contains("friday")) targetDayOfWeek = Calendar.FRIDAY;
            else if (d.contains("saturday")) targetDayOfWeek = Calendar.SATURDAY;
            else if (d.contains("sunday")) targetDayOfWeek = Calendar.SUNDAY;

            if (targetDayOfWeek != -1) {
                int currentDayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
                int daysToAdd = (targetDayOfWeek - currentDayOfWeek + 7) % 7;
                if (daysToAdd == 0) daysToAdd = 7;
                cal.add(Calendar.DAY_OF_YEAR, daysToAdd);
            }
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
            return sdf.format(cal.getTime());
        } catch (Exception e) {
            return clean;
        }
    }
}