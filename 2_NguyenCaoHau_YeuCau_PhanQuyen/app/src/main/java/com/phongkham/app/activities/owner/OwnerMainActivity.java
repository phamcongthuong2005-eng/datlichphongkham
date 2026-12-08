package com.phongkham.app.activities.owner;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.phongkham.app.R;
import com.phongkham.app.activities.AuthActivity;
import com.phongkham.app.activities.admin.AdminAuditLogsActivity;
import com.phongkham.app.activities.admin.AdminManageUsersActivity;
import com.phongkham.app.network.TcpClient;
import com.phongkham.app.utils.SessionManager;

import org.json.JSONObject;

import java.text.NumberFormat;
import java.util.Locale;

public class OwnerMainActivity extends AppCompatActivity {
    private TextView summary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_main);
        SessionManager session = new SessionManager(this);
        ((TextView) findViewById(R.id.tvOwnerHeaderName)).setText(session.getFullName());
        summary = findViewById(R.id.tvOwnerSummary);
        findViewById(R.id.btnOwnerAccounts).setOnClickListener(v ->
                startActivity(new Intent(this, AdminManageUsersActivity.class)));
        findViewById(R.id.btnOwnerAudit).setOnClickListener(v ->
                startActivity(new Intent(this, AdminAuditLogsActivity.class)));
        findViewById(R.id.btnOwnerOperations).setOnClickListener(v ->
                startActivity(new Intent(this, com.phongkham.app.activities.ClinicOperationsActivity.class)));
        findViewById(R.id.btnOwnerLogout).setOnClickListener(v -> {
            session.logout();
            startActivity(new Intent(this, AuthActivity.class));
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        TcpClient.sendRequest("REPORT_SUMMARY", null, new TcpClient.ResponseCallback() {
            @Override public void onSuccess(JSONObject response) {
                JSONObject report = response.optJSONObject("data");
                if (report == null || isFinishing()) return;
                String amount = NumberFormat.getIntegerInstance(new Locale("vi", "VN"))
                        .format(report.optLong("revenue"));
                summary.setText("Tổng số lịch hẹn: " + report.optInt("appointments")
                        + "\nĐã khám: " + report.optInt("completed")
                        + "\nDoanh thu đã thu: " + amount + " ₫"
                        + "\nTài sản cần xử lý: " + report.optInt("assetIssues")
                        + "\nĐề xuất chờ duyệt: " + report.optInt("pendingProposals"));
            }

            @Override public void onError(String message) {
                summary.setText(message);
            }
        });
    }
}
