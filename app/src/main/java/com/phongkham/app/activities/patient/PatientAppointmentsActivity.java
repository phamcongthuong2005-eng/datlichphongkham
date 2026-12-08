package com.phongkham.app.activities.patient;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.phongkham.app.R;
import com.phongkham.app.adapters.AppointmentAdapter;
import com.phongkham.app.business.BusinessRulesValidator;
import com.phongkham.app.models.Appointment;
import com.phongkham.app.models.User;
import com.phongkham.app.network.TcpClient;
import com.phongkham.app.network.TcpJsonParser;
import com.phongkham.app.utils.SessionManager;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class PatientAppointmentsActivity extends AppCompatActivity {
    private BusinessRulesValidator rulesValidator;
    private SessionManager sessionManager;

    private ImageView ivBack;
    private TextView tvEmptyState;
    private RecyclerView rvPatientAppointments;
    private AppointmentAdapter adapter;
    private List<Appointment> appointmentList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_patient_appointments);

        TcpClient.init(this);
        rulesValidator = new BusinessRulesValidator(this);
        sessionManager = new SessionManager(this);

        initViews();
        loadAppointments();
    }

    private void initViews() {
        ivBack = findViewById(R.id.ivBack);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        rvPatientAppointments = findViewById(R.id.rvPatientAppointments);

        ivBack.setOnClickListener(v -> finish());
        rvPatientAppointments.setLayoutManager(new LinearLayoutManager(this));
    }

    private void loadAppointments() {
        JSONObject req = new JSONObject();
        try { req.put("patientId", sessionManager.getUserId()); } catch (Exception ignored) {}

        TcpClient.sendRequest("GET_PATIENT_APPOINTMENTS", req, new TcpClient.ResponseCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                if (isFinishing() || isDestroyed()) return;
                appointmentList = TcpJsonParser.parseAppointments(response.optJSONArray("data"));

                if (appointmentList.isEmpty()) {
                    tvEmptyState.setVisibility(View.VISIBLE);
                    rvPatientAppointments.setVisibility(View.GONE);
                } else {
                    tvEmptyState.setVisibility(View.GONE);
                    rvPatientAppointments.setVisibility(View.VISIBLE);

                    adapter = new AppointmentAdapter(PatientAppointmentsActivity.this, appointmentList, User.ROLE_PATIENT,
                            new AppointmentAdapter.OnAppointmentActionListener() {
                                @Override
                                public void onPrimaryAction(Appointment appointment) {
                                    if (Appointment.STATUS_COMPLETED.equals(appointment.getStatus())) {
                                        Intent intent = new Intent(PatientAppointmentsActivity.this, MedicalRecordDetailActivity.class);
                                        intent.putExtra("appointment", appointment);
                                        startActivity(intent);
                                    } else {
                                        showAppointmentDetailDialog(appointment);
                                    }
                                }

                                @Override
                                public void onSecondaryAction(Appointment appointment) {
                                    if (Appointment.STATUS_COMPLETED.equals(appointment.getStatus())) {
                                        Intent intent = new Intent(PatientAppointmentsActivity.this, ReviewDoctorActivity.class);
                                        intent.putExtra("appointment", appointment);
                                        startActivity(intent);
                                    } else {
                                        handleCancelAppointment(appointment);
                                    }
                                }

                                @Override
                                public void onItemClick(Appointment appointment) {
                                    if (Appointment.STATUS_COMPLETED.equals(appointment.getStatus())) {
                                        Intent intent = new Intent(PatientAppointmentsActivity.this, MedicalRecordDetailActivity.class);
                                        intent.putExtra("appointment", appointment);
                                        startActivity(intent);
                                    } else {
                                        showAppointmentDetailDialog(appointment);
                                    }
                                }
                            });
                    rvPatientAppointments.setAdapter(adapter);
                }
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                tvEmptyState.setVisibility(View.VISIBLE);
                rvPatientAppointments.setVisibility(View.GONE);
                Toast.makeText(PatientAppointmentsActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void handleCancelAppointment(Appointment appt) {
        if (!rulesValidator.canCancelOrReschedule(appt.getAppointmentDate(), appt.getTimeSlot())) {
            int minHours = rulesValidator.getMinHoursBeforeCancel();
            new AlertDialog.Builder(this)
                    .setTitle("Không thể hủy lịch")
                    .setMessage("Theo quy định của phòng khám, bạn chỉ có thể hủy lịch trước giờ khám tối thiểu " + minHours + " tiếng.")
                    .setPositiveButton("Đã hiểu", null)
                    .show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Xác nhận hủy lịch khám")
                .setMessage("Bạn có chắc chắn muốn hủy lịch khám mã " + appt.getAppointmentCode() + " không?")
                .setPositiveButton("Hủy lịch này", (dialog, which) -> {
                    JSONObject req = new JSONObject();
                    try {
                        req.put("appointmentId", appt.getId());
                        req.put("status", Appointment.STATUS_CANCELLED);
                        req.put("reason", "Bệnh nhân hủy qua ứng dụng");
                    } catch (Exception ignored) {}

                    TcpClient.sendRequest("UPDATE_APPOINTMENT_STATUS", req, new TcpClient.ResponseCallback() {
                        @Override
                        public void onSuccess(JSONObject response) {
                            if (isFinishing() || isDestroyed()) return;
                            Toast.makeText(PatientAppointmentsActivity.this, "✅ [TCP] Đã hủy lịch hẹn thành công!", Toast.LENGTH_SHORT).show();
                            loadAppointments();
                        }

                        @Override
                        public void onError(String errorMessage) {
                            if (isFinishing() || isDestroyed()) return;
                            Toast.makeText(PatientAppointmentsActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton("Giữ lại lịch", null)
                .show();
    }

    private void showAppointmentDetailDialog(Appointment appt) {
        new AlertDialog.Builder(this)
                .setTitle("Chi tiết lịch hẹn: " + appt.getAppointmentCode())
                .setMessage("• Bác sĩ: " + appt.getDoctorName() + " (" + appt.getSpecialtyName() + ")\n" +
                        "• Ngày khám: " + appt.getAppointmentDate() + "\n" +
                        "• Khung giờ: " + appt.getTimeSlot() + "\n" +
                        "• Loại khám: " + appt.getAppointmentType() + "\n" +
                        "• Trạng thái: " + appt.getStatus() + "\n" +
                        "• Số thứ tự tiếp nhận: #" + (appt.getQueueNumber() > 0 ? appt.getQueueNumber() : "Chưa cấp") + "\n" +
                        "• Triệu chứng: " + appt.getSymptoms() + "\n" +
                        "• Thời gian đặt: " + appt.getCreatedAt())
                .setPositiveButton("Đóng", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAppointments();
    }
}
