package com.phongkham.app.activities.staff;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.phongkham.app.R;
import com.phongkham.app.adapters.TimeSlotAdapter;
import com.phongkham.app.models.Appointment;
import com.phongkham.app.models.Doctor;
import com.phongkham.app.models.TimeSlot;
import com.phongkham.app.network.TcpClient;
import com.phongkham.app.network.TcpJsonParser;
import com.phongkham.app.utils.DateTimeUtils;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class StaffCreateBookingActivity extends AppCompatActivity {
    private ImageView ivBack;
    private EditText etStaffPatientName, etStaffPatientPhone, etStaffSelectDate, etStaffSymptoms;
    private Spinner spinnerStaffDoctor;
    private RecyclerView rvStaffSlots;
    private Button btnStaffSubmitBooking;

    private List<Doctor> doctorList = new ArrayList<>();
    private List<TimeSlot> slotList = new ArrayList<>();
    private TimeSlotAdapter slotAdapter;
    private Doctor selectedDoctor;
    private String selectedDate = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_create_booking);

        TcpClient.init(this);
        selectedDate = DateTimeUtils.getToday();

        initViews();
        setupDoctors();
        setupDatePicker();
        setupListeners();
    }

    private void initViews() {
        ivBack = findViewById(R.id.ivBack);
        etStaffPatientName = findViewById(R.id.etStaffPatientName);
        etStaffPatientPhone = findViewById(R.id.etStaffPatientPhone);
        etStaffSelectDate = findViewById(R.id.etStaffSelectDate);
        etStaffSymptoms = findViewById(R.id.etStaffSymptoms);
        spinnerStaffDoctor = findViewById(R.id.spinnerStaffDoctor);
        rvStaffSlots = findViewById(R.id.rvStaffSlots);
        btnStaffSubmitBooking = findViewById(R.id.btnStaffSubmitBooking);

        etStaffSelectDate.setText(selectedDate);
        rvStaffSlots.setLayoutManager(new GridLayoutManager(this, 2));
    }

    private void setupDoctors() {
        JSONObject req = new JSONObject();
        try {
            req.put("keyword", "");
            req.put("specialtyId", 0);
        } catch (Exception ignored) {}

        TcpClient.sendRequest("GET_DOCTORS", req, new TcpClient.ResponseCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                if (isFinishing() || isDestroyed()) return;
                doctorList = TcpJsonParser.parseDoctors(response.optJSONArray("data"));
                List<String> docNames = new ArrayList<>();
                for (Doctor d : doctorList) {
                    docNames.add(d.getFullName() + " (" + d.getSpecialtyName() + ")");
                }
                ArrayAdapter<String> adapter = new ArrayAdapter<>(StaffCreateBookingActivity.this,
                        android.R.layout.simple_spinner_dropdown_item, docNames);
                spinnerStaffDoctor.setAdapter(adapter);

                spinnerStaffDoctor.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        if (position < doctorList.size()) {
                            selectedDoctor = doctorList.get(position);
                            loadTimeSlots();
                        }
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {}
                });
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(StaffCreateBookingActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setupDatePicker() {
        etStaffSelectDate.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                Calendar cal = Calendar.getInstance();
                cal.set(year, month, dayOfMonth);
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                selectedDate = sdf.format(cal.getTime());
                etStaffSelectDate.setText(selectedDate);
                loadTimeSlots();
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
            dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            dialog.show();
        });
    }

    private void loadTimeSlots() {
        if (selectedDoctor == null) return;
        JSONObject req = new JSONObject();
        try {
            req.put("doctorId", selectedDoctor.getId());
            req.put("date", selectedDate);
        } catch (Exception ignored) {}

        TcpClient.sendRequest("GET_AVAILABLE_SLOTS", req, new TcpClient.ResponseCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                if (isFinishing() || isDestroyed()) return;
                slotList.clear();
                if (!response.optBoolean("isOnLeave", false)) {
                    slotList = TcpJsonParser.parseTimeSlots(response.optJSONArray("data"));
                } else {
                    Toast.makeText(StaffCreateBookingActivity.this,
                            "⚠️ Bác sĩ nghỉ phép ngày " + selectedDate, Toast.LENGTH_LONG).show();
                }
                slotAdapter = new TimeSlotAdapter(StaffCreateBookingActivity.this, slotList, slot -> {});
                rvStaffSlots.setAdapter(slotAdapter);
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(StaffCreateBookingActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setupListeners() {
        ivBack.setOnClickListener(v -> finish());
        btnStaffSubmitBooking.setOnClickListener(v -> handleCreateBooking());
    }

    private void handleCreateBooking() {
        if (selectedDoctor == null) {
            Toast.makeText(this, "Vui lòng chọn bác sĩ!", Toast.LENGTH_SHORT).show();
            return;
        }
        String patientName = etStaffPatientName.getText().toString().trim();
        String patientPhone = etStaffPatientPhone.getText().toString().trim();
        String symptoms = etStaffSymptoms.getText().toString().trim();

        if (patientName.isEmpty() || patientPhone.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập họ tên và số điện thoại bệnh nhân!", Toast.LENGTH_SHORT).show();
            return;
        }

        TimeSlot selectedSlot = slotAdapter != null ? slotAdapter.getSelectedSlot() : null;
        if (selectedSlot == null) {
            Toast.makeText(this, "Vui lòng chọn khung giờ khám còn trống!", Toast.LENGTH_SHORT).show();
            return;
        }

        JSONObject bookData = new JSONObject();
        try {
            bookData.put("patientId", 0);
            bookData.put("patientName", patientName);
            bookData.put("patientPhone", patientPhone);
            bookData.put("doctorId", selectedDoctor.getId());
            bookData.put("doctorName", selectedDoctor.getFullName());
            bookData.put("specialtyName", selectedDoctor.getSpecialtyName());
            bookData.put("appointmentDate", selectedDate);
            bookData.put("timeSlot", selectedSlot.getSlotTime());
            bookData.put("symptoms", symptoms.isEmpty() ? "Đặt lịch trực tiếp tại quầy" : symptoms);
            bookData.put("appointmentType", "Khám không hẹn");
            bookData.put("status", Appointment.STATUS_CONFIRMED);
            bookData.put("fee", selectedDoctor.getConsultationFee());
        } catch (Exception ignored) {}

        TcpClient.sendRequest("BOOK_APPOINTMENT", bookData, new TcpClient.ResponseCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                if (isFinishing() || isDestroyed()) return;
                String code = response.optString("appointmentCode");
                JSONObject apptObj = response.optJSONObject("appointment");
                int queueNo = apptObj != null ? apptObj.optInt("queueNumber", 1) : 1;

                new AlertDialog.Builder(StaffCreateBookingActivity.this)
                        .setTitle("🎉 Tạo lịch hẹn qua TCP thành công!")
                        .setMessage("Mã lịch hẹn: " + code + "\n" +
                                "Số thứ tự: STT #" + queueNo + "\n" +
                                "Bệnh nhân: " + patientName + " (" + patientPhone + ")\n" +
                                "Bác sĩ: " + selectedDoctor.getFullName() + "\n" +
                                "Thời gian: " + selectedDate + " • " + selectedSlot.getSlotTime())
                        .setPositiveButton("Hoàn tất", (dialog, which) -> finish())
                        .show();
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(StaffCreateBookingActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }
}
