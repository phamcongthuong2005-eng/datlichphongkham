package com.phongkham.app.activities.doctor;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.phongkham.app.R;
import com.phongkham.app.activities.AuthActivity;
import com.phongkham.app.database.UserDao;
import com.phongkham.app.models.Doctor;
import com.phongkham.app.models.User;
import com.phongkham.app.network.TcpClient;
import com.phongkham.app.network.TcpJsonParser;
import com.phongkham.app.utils.DateTimeUtils;
import com.phongkham.app.utils.SessionManager;

import org.json.JSONObject;

public class DoctorMainActivity extends AppCompatActivity {
    private SessionManager sessionManager;
    private UserDao userDao;

    private TextView tvDoctorHeaderName;
    private ImageView ivDoctorLogout;
    private TextView tvEditDoctorProfile;
    private TextView tvDoctorFullNameTitle, tvDoctorSpecialty, tvDoctorRoom, tvDoctorFee, tvDoctorExperience, tvDoctorPhone;
    private CardView cardDoctorAppointments, cardDoctorFlexibleSlots, cardDoctorWeeklySchedule;

    private Doctor currentDoctor;
    private User currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor_main);

        TcpClient.init(this);
        sessionManager = new SessionManager(this);
        userDao = new UserDao(this);

        initViews();
        loadDoctorProfile();
        setupListeners();
    }

    private void initViews() {
        tvDoctorHeaderName = findViewById(R.id.tvDoctorHeaderName);
        ivDoctorLogout = findViewById(R.id.ivDoctorLogout);
        tvEditDoctorProfile = findViewById(R.id.tvEditDoctorProfile);

        tvDoctorFullNameTitle = findViewById(R.id.tvDoctorFullNameTitle);
        tvDoctorSpecialty = findViewById(R.id.tvDoctorSpecialty);
        tvDoctorRoom = findViewById(R.id.tvDoctorRoom);
        tvDoctorFee = findViewById(R.id.tvDoctorFee);
        tvDoctorExperience = findViewById(R.id.tvDoctorExperience);
        tvDoctorPhone = findViewById(R.id.tvDoctorPhone);

        cardDoctorAppointments = findViewById(R.id.cardDoctorAppointments);
        cardDoctorFlexibleSlots = findViewById(R.id.cardDoctorFlexibleSlots);
        cardDoctorWeeklySchedule = findViewById(R.id.cardDoctorWeeklySchedule);
    }

    private void loadDoctorProfile() {
        int userId = sessionManager.getUserId();
        currentUser = userDao.getUserById(userId);

        JSONObject req = new JSONObject();
        try { req.put("userId", userId); } catch (Exception ignored) {}

        TcpClient.sendRequest("GET_DOCTOR_BY_USER", req, new TcpClient.ResponseCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                if (isFinishing() || isDestroyed()) return;
                currentDoctor = TcpJsonParser.parseDoctor(response.optJSONObject("data"));
                if (currentDoctor != null) {
                    String degree = currentDoctor.getDegree() != null ? currentDoctor.getDegree() + " " : "";
                    tvDoctorHeaderName.setText("Xin chào, " + degree + currentDoctor.getFullName());
                    tvDoctorFullNameTitle.setText(degree + currentDoctor.getFullName());
                    tvDoctorSpecialty.setText("• Chuyên khoa: " + currentDoctor.getSpecialtyName());
                    tvDoctorRoom.setText("• Phòng khám: Phòng 101");
                    tvDoctorFee.setText("• Giá khám: " + DateTimeUtils.formatCurrency(currentDoctor.getConsultationFee()));
                    tvDoctorExperience.setText("• Kinh nghiệm: " + currentDoctor.getExperienceYears() + " năm");

                    String phone = (currentUser != null && currentUser.getPhone() != null && !currentUser.getPhone().isEmpty())
                            ? currentUser.getPhone() : "0900000002";
                    tvDoctorPhone.setText("• SĐT: " + phone);
                }
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(DoctorMainActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setupListeners() {
        cardDoctorAppointments.setOnClickListener(v -> {
            Intent intent = new Intent(DoctorMainActivity.this, DoctorAppointmentsActivity.class);
            startActivity(intent);
        });

        cardDoctorFlexibleSlots.setOnClickListener(v -> {
            Intent intent = new Intent(DoctorMainActivity.this, DoctorSlotToggleActivity.class);
            startActivity(intent);
        });

        cardDoctorWeeklySchedule.setOnClickListener(v -> {
            Intent intent = new Intent(DoctorMainActivity.this, DoctorScheduleActivity.class);
            intent.putExtra("doctor", currentDoctor);
            startActivity(intent);
        });

        tvEditDoctorProfile.setOnClickListener(v -> showEditProfileDialog());

        ivDoctorLogout.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Đăng xuất")
                    .setMessage("Bạn có chắc chắn muốn đăng xuất tài khoản Bác sĩ?")
                    .setPositiveButton("Đăng xuất", (dialog, which) -> {
                        sessionManager.logout();
                        startActivity(new Intent(DoctorMainActivity.this, AuthActivity.class));
                        finish();
                    })
                    .setNegativeButton("Hủy", null)
                    .show();
        });
    }

    private void showEditProfileDialog() {
        if (currentDoctor == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Chỉnh sửa thông tin Bác sĩ");

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_doctor, null);
        EditText etDoctorName = dialogView.findViewById(R.id.etDocName);
        EditText etDoctorDegree = dialogView.findViewById(R.id.etDocDegree);
        EditText etDoctorExp = dialogView.findViewById(R.id.etDocExp);
        EditText etDoctorFee = dialogView.findViewById(R.id.etDocFee);
        EditText etDoctorBio = dialogView.findViewById(R.id.etDocBio);

        etDoctorName.setText(currentDoctor.getFullName());
        etDoctorDegree.setText(currentDoctor.getDegree());
        etDoctorExp.setText(String.valueOf(currentDoctor.getExperienceYears()));
        etDoctorFee.setText(String.valueOf((long) currentDoctor.getConsultationFee()));
        etDoctorBio.setText(currentDoctor.getBio());

        builder.setView(dialogView);
        builder.setPositiveButton("Lưu cập nhật", (dialog, which) -> {
            JSONObject req = new JSONObject();
            try {
                req.put("id", currentDoctor.getId());
                req.put("fullName", etDoctorName.getText().toString().trim());
                req.put("degree", etDoctorDegree.getText().toString().trim());
                req.put("experienceYears", Integer.parseInt(etDoctorExp.getText().toString().trim()));
                req.put("consultationFee", Double.parseDouble(etDoctorFee.getText().toString().trim()));
                req.put("bio", etDoctorBio.getText().toString().trim());
            } catch (Exception ignored) {}

            TcpClient.sendRequest("UPDATE_DOCTOR", req, new TcpClient.ResponseCallback() {
                @Override
                public void onSuccess(JSONObject response) {
                    if (isFinishing() || isDestroyed()) return;
                    Toast.makeText(DoctorMainActivity.this, "✅ [TCP] Đã cập nhật hồ sơ bác sĩ thành công!", Toast.LENGTH_SHORT).show();
                    loadDoctorProfile();
                }

                @Override
                public void onError(String errorMessage) {
                    if (isFinishing() || isDestroyed()) return;
                    Toast.makeText(DoctorMainActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        });
        builder.setNegativeButton("Hủy", null);
        builder.show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDoctorProfile();
    }
}
