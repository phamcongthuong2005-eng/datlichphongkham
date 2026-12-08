package com.phongkham.app.activities.admin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.phongkham.app.R;
import com.phongkham.app.activities.AuthActivity;
import com.phongkham.app.utils.SessionManager;

public class AdminMainActivity extends AppCompatActivity {
    private SessionManager sessionManager;

    private TextView tvAdminHeaderName;
    private ImageView ivAdminLogout;
    private CardView cardManageUsers, cardManageDoctors, cardConfigSlots, cardReports, cardAuditLogs, cardManageRooms, cardManageShifts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_main);

        sessionManager = new SessionManager(this);

        initViews();
        setupListeners();
    }

    private void initViews() {
        tvAdminHeaderName = findViewById(R.id.tvAdminHeaderName);
        ivAdminLogout = findViewById(R.id.ivAdminLogout);

        cardManageUsers = findViewById(R.id.cardManageUsers);
        cardManageDoctors = findViewById(R.id.cardManageDoctors);
        cardConfigSlots = findViewById(R.id.cardConfigSlots);
        cardReports = findViewById(R.id.cardReports);
        cardAuditLogs = findViewById(R.id.cardAuditLogs);
        cardManageRooms = findViewById(R.id.cardManageRooms);
        cardManageShifts = findViewById(R.id.cardManageShifts);

        for (CardView card : new CardView[]{cardManageDoctors, cardConfigSlots, cardReports, cardAuditLogs,
                cardManageRooms, cardManageShifts}) card.setVisibility(android.view.View.GONE);
        findViewById(R.id.adminSummaryLabel).setVisibility(android.view.View.GONE);
        findViewById(R.id.adminSummaryCards).setVisibility(android.view.View.GONE);
        tvAdminHeaderName.setText("Quản trị viên: " + sessionManager.getFullName());
    }

    private void setupListeners() {
        cardReports.setVisibility(android.view.View.VISIBLE);
        cardReports.setOnClickListener(v -> viewHealth());
        cardManageUsers.setOnClickListener(v -> startActivity(new Intent(this, AdminManageUsersActivity.class)));

        ivAdminLogout.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Đăng xuất")
                    .setMessage("Bạn có chắc chắn muốn đăng xuất tài khoản Quản trị viên?")
                    .setPositiveButton("Đăng xuất", (dialog, which) -> {
                        sessionManager.logout();
                        startActivity(new Intent(AdminMainActivity.this, AuthActivity.class));
                        finish();
                    })
                    .setNegativeButton("Hủy", null)
                    .show();
        });
    }

    private void viewHealth() {
        com.phongkham.app.network.TcpClient.sendRequest("SYSTEM_HEALTH", null,
                new com.phongkham.app.network.TcpClient.ResponseCallback() {
            @Override public void onSuccess(org.json.JSONObject response) {
                org.json.JSONObject view = response.optJSONObject("data");
                if (view == null || isFinishing()) return;
                String content = "Kết nối đang xử lý " + view.optInt("activeWorkers")
                        + "\nYêu cầu chờ " + view.optInt("queuedRequests")
                        + "\nKết nối vượt giới hạn " + view.optLong("rejectedConnections")
                        + "\nKích thước CSDL " + view.optLong("databaseBytes") + " byte"
                        + "\nSao lưu gần nhất " + view.optString("latestBackupDate", "Chưa có");
                new AlertDialog.Builder(AdminMainActivity.this).setTitle("Giám sát kỹ thuật").setMessage(content)
                        .setPositiveButton("Đóng", null).show();
            }
            @Override public void onError(String message) {
                android.widget.Toast.makeText(AdminMainActivity.this, message, android.widget.Toast.LENGTH_LONG).show();
            }
        });
    }

}
