package com.phongkham.app.activities.doctor;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.phongkham.app.R;
import com.phongkham.app.models.Doctor;
import com.phongkham.app.network.TcpClient;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class DoctorScheduleActivity extends AppCompatActivity {
    private ImageView ivBack;
    private EditText etWorkingDays, etDoctorBio, etLeaveDate, etLeaveReason;
    private Button btnSubmitLeave, btnSaveSchedule;

    private Doctor doctor;
    private String selectedLeaveDate = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor_schedule);

        TcpClient.init(this);
        doctor = (Doctor) getIntent().getSerializableExtra("doctor");

        initViews();
        displayData();
        setupDatePicker();
        setupListeners();
    }

    private void initViews() {
        ivBack = findViewById(R.id.ivBack);
        etWorkingDays = findViewById(R.id.etWorkingDays);
        etDoctorBio = findViewById(R.id.etDoctorBio);
        etLeaveDate = findViewById(R.id.etLeaveDate);
        etLeaveReason = findViewById(R.id.etLeaveReason);
        btnSubmitLeave = findViewById(R.id.btnSubmitLeave);
        btnSaveSchedule = findViewById(R.id.btnSaveSchedule);
    }

    private void displayData() {
        if (doctor != null) {
            etWorkingDays.setText(doctor.getWorkingDays());
            etDoctorBio.setText(doctor.getBio());
        }
    }

    private void setupDatePicker() {
        etLeaveDate.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                Calendar cal = Calendar.getInstance();
                cal.set(year, month, dayOfMonth);
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                selectedLeaveDate = sdf.format(cal.getTime());
                etLeaveDate.setText(selectedLeaveDate);
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
            dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            dialog.show();
        });
    }

    private void setupListeners() {
        ivBack.setOnClickListener(v -> finish());

        btnSaveSchedule.setOnClickListener(v -> {
            if (doctor == null) return;
            JSONObject req = new JSONObject();
            try {
                req.put("id", doctor.getId());
                req.put("workingDays", etWorkingDays.getText().toString().trim());
                req.put("bio", etDoctorBio.getText().toString().trim());
            } catch (Exception ignored) {}

            TcpClient.sendRequest("UPDATE_DOCTOR", req, new TcpClient.ResponseCallback() {
                @Override
                public void onSuccess(JSONObject response) {
                    if (isFinishing() || isDestroyed()) return;
                    Toast.makeText(DoctorScheduleActivity.this, "✅ [TCP] Đã cập nhật lịch làm việc thành công!", Toast.LENGTH_SHORT).show();
                    finish();
                }

                @Override
                public void onError(String errorMessage) {
                    if (isFinishing() || isDestroyed()) return;
                    Toast.makeText(DoctorScheduleActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        });

        btnSubmitLeave.setOnClickListener(v -> {
            if (selectedLeaveDate.isEmpty()) {
                Toast.makeText(this, "Vui lòng chọn ngày muốn đăng ký nghỉ!", Toast.LENGTH_SHORT).show();
                return;
            }
            String reason = etLeaveReason.getText().toString().trim();

            new AlertDialog.Builder(this)
                    .setTitle("Xác nhận đăng ký nghỉ")
                    .setMessage("Đăng ký nghỉ trực ngày " + selectedLeaveDate + " với lý do: " + (reason.isEmpty() ? "Việc cá nhân" : reason) + "?\n(Server TCP sẽ vô hiệu hóa khung giờ đặt khám ngày này)")
                    .setPositiveButton("Xác nhận", (dialog, which) -> {
                        int docId = doctor != null ? doctor.getId() : 1;
                        JSONObject req = new JSONObject();
                        try {
                            req.put("doctorId", docId);
                            req.put("date", selectedLeaveDate);
                            req.put("reason", reason.isEmpty() ? "Việc cá nhân" : reason);
                        } catch (Exception ignored) {}

                        TcpClient.sendRequest("REGISTER_DOCTOR_LEAVE", req, new TcpClient.ResponseCallback() {
                            @Override
                            public void onSuccess(JSONObject response) {
                                if (isFinishing() || isDestroyed()) return;
                                Toast.makeText(DoctorScheduleActivity.this,
                                        "✅ [TCP] Đã gửi đăng ký nghỉ phép ngày " + selectedLeaveDate + " lên Server!", Toast.LENGTH_LONG).show();
                                etLeaveDate.setText("");
                                etLeaveReason.setText("");
                            }

                            @Override
                            public void onError(String errorMessage) {
                                if (isFinishing() || isDestroyed()) return;
                                Toast.makeText(DoctorScheduleActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                            }
                        });
                    })
                    .setNegativeButton("Hủy", null)
                    .show();
        });
    }
}
