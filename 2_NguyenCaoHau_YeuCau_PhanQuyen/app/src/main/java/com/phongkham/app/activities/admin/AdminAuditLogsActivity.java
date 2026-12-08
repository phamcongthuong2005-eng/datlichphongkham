package com.phongkham.app.activities.admin;

import android.os.Bundle;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.phongkham.app.R;
import com.phongkham.app.adapters.AuditLogAdapter;
import com.phongkham.app.network.TcpClient;
import com.phongkham.app.models.AuditLog;


public class AdminAuditLogsActivity extends AppCompatActivity {
    private ImageView ivBack;
    private RecyclerView rvAdminAuditLogs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_audit_logs);


        initViews();
        loadAuditLogs();
    }

    private void initViews() {
        ivBack = findViewById(R.id.ivBack);
        rvAdminAuditLogs = findViewById(R.id.rvAdminAuditLogs);

        ivBack.setOnClickListener(v -> finish());
        rvAdminAuditLogs.setLayoutManager(new LinearLayoutManager(this));
    }

    private void loadAuditLogs() {
        TcpClient.sendRequest("GET_AUDIT_LOGS", null, new TcpClient.ResponseCallback() {
            @Override public void onSuccess(org.json.JSONObject response) {
                java.util.List<AuditLog> logs = new java.util.ArrayList<>();
                org.json.JSONArray rows = response.optJSONArray("data");
                for (int i = 0; rows != null && i < rows.length(); i++) {
                    org.json.JSONObject row = rows.optJSONObject(i);
                    logs.add(new AuditLog(row.optInt("id"), row.optInt("userId"), row.optString("userName"),
                            row.optString("userRole"), row.optString("action"),
                            row.optString("details") + " · " + row.optString("requestId"), row.optString("timestamp")));
                }
                if (!isFinishing()) rvAdminAuditLogs.setAdapter(new AuditLogAdapter(AdminAuditLogsActivity.this, logs));
            }

            @Override public void onError(String message) {
                android.widget.Toast.makeText(AdminAuditLogsActivity.this, message, android.widget.Toast.LENGTH_LONG).show();
            }
        });
    }
}
