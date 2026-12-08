package com.phongkham.app.activities.staff;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.phongkham.app.R;
import com.phongkham.app.adapters.AppointmentAdapter;
import com.phongkham.app.models.Appointment;
import com.phongkham.app.models.Doctor;
import com.phongkham.app.models.User;
import com.phongkham.app.network.TcpClient;
import com.phongkham.app.network.TcpJsonParser;
import com.phongkham.app.utils.DateTimeUtils;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class StaffQueueTodayActivity extends AppCompatActivity {
    private ImageView ivBack;
    private Spinner spinnerQueueDoctor;
    private TextView tvQueueCount, tvQueueEmptyState;
    private RecyclerView rvStaffQueue;

    private List<Doctor> doctorList = new ArrayList<>();
    private final List<Appointment> queueList = new ArrayList<>();
    private AppointmentAdapter adapter;
    private Integer selectedDoctorId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_queue_today);

        TcpClient.init(this);
        initViews();
        setupDoctorSpinner();
    }

    private void initViews() {
        ivBack = findViewById(R.id.ivBack);
        spinnerQueueDoctor = findViewById(R.id.spinnerQueueDoctor);
        tvQueueCount = findViewById(R.id.tvQueueCount);
        tvQueueEmptyState = findViewById(R.id.tvQueueEmptyState);
        rvStaffQueue = findViewById(R.id.rvStaffQueue);

        ivBack.setOnClickListener(v -> finish());
        rvStaffQueue.setLayoutManager(new LinearLayoutManager(this));
    }

    private void setupDoctorSpinner() {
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
                List<String> names = new ArrayList<>();
                names.add("--- Tất cả bác sĩ hôm nay ---");
                for (Doctor d : doctorList) {
                    names.add(d.getFullName() + " (" + d.getSpecialtyName() + ")");
                }

                ArrayAdapter<String> spinAdapter = new ArrayAdapter<>(StaffQueueTodayActivity.this,
                        android.R.layout.simple_spinner_dropdown_item, names);
                spinnerQueueDoctor.setAdapter(spinAdapter);

                spinnerQueueDoctor.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        if (position == 0) {
                            selectedDoctorId = null;
                        } else if (position - 1 < doctorList.size()) {
                            selectedDoctorId = doctorList.get(position - 1).getId();
                        }
                        loadQueue();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {}
                });
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(StaffQueueTodayActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void loadQueue() {
        String today = DateTimeUtils.getToday();
        JSONObject req = new JSONObject();
        try { req.put("date", today); } catch (Exception ignored) {}

        TcpClient.sendRequest("GET_ALL_APPOINTMENTS", req, new TcpClient.ResponseCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                if (isFinishing() || isDestroyed()) return;
                List<Appointment> allToday = TcpJsonParser.parseAppointments(response.optJSONArray("data"));

                queueList.clear();
                for (Appointment a : allToday) {
                    boolean isCheckedIn = a.getQueueNumber() > 0 ||
                            Appointment.STATUS_CONFIRMED.equals(a.getStatus()) ||
                            Appointment.STATUS_WAITING.equals(a.getStatus()) ||
                            Appointment.STATUS_CALLED.equals(a.getStatus()) ||
                            Appointment.STATUS_EXAMINING.equals(a.getStatus());

                    if (isCheckedIn && !Appointment.STATUS_CANCELLED.equals(a.getStatus())) {
                        if (selectedDoctorId == null || a.getDoctorId() == selectedDoctorId) {
                            queueList.add(a);
                        }
                    }
                }

                tvQueueCount.setText("Hàng chờ hôm nay: " + queueList.size() + " bệnh nhân");
                if (queueList.isEmpty()) {
                    rvStaffQueue.setVisibility(View.GONE);
                    tvQueueEmptyState.setVisibility(View.VISIBLE);
                } else {
                    rvStaffQueue.setVisibility(View.VISIBLE);
                    tvQueueEmptyState.setVisibility(View.GONE);

                    adapter = new AppointmentAdapter(StaffQueueTodayActivity.this, queueList, User.ROLE_STAFF,
                            new AppointmentAdapter.OnAppointmentActionListener() {
                                @Override
                                public void onPrimaryAction(Appointment appointment) {
                                    Toast.makeText(StaffQueueTodayActivity.this,
                                            "Đã gọi loa mời BN " + appointment.getPatientName() + " (STT " + appointment.getQueueNumber() + ") vào khám!",
                                            Toast.LENGTH_SHORT).show();
                                }

                                @Override
                                public void onSecondaryAction(Appointment appointment) {}

                                @Override
                                public void onItemClick(Appointment appointment) {
                                    Toast.makeText(StaffQueueTodayActivity.this,
                                            "Bệnh nhân: " + appointment.getPatientName() + " - STT " + appointment.getQueueNumber(),
                                            Toast.LENGTH_SHORT).show();
                                }
                            });
                    rvStaffQueue.setAdapter(adapter);
                }
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(StaffQueueTodayActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadQueue();
    }
}
