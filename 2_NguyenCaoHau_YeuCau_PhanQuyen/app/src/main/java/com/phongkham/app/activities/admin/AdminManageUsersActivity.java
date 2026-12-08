package com.phongkham.app.activities.admin;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.phongkham.app.R;
import com.phongkham.app.adapters.UserAdapter;
import com.phongkham.app.models.User;
import com.phongkham.app.network.TcpClient;
import com.phongkham.app.utils.SessionManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class AdminManageUsersActivity extends AppCompatActivity {
    private static final String[] ROLE_CODES = {"ADMIN", "HR_MANAGER", "OPS_MANAGER", "DOCTOR",
            "NURSE", "STAFF", "ACCOUNTANT", "FACILITY"};
    private static final String[] ROLE_LABELS = {"Admin", "Quản lý nhân sự", "Quản lý vận hành", "Bác sĩ",
            "Phụ tá / Điều dưỡng", "Lễ tân", "Kế toán", "Kỹ thuật cơ sở vật chất"};
    private TextView count;
    private RecyclerView users;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_manage_users);
        session = new SessionManager(this);
        findViewById(R.id.ivBack).setOnClickListener(v -> finish());
        count = findViewById(R.id.tvUserCount);
        users = findViewById(R.id.rvAdminUsers);
        users.setLayoutManager(new LinearLayoutManager(this));
        loadUsers();
    }

    private void loadUsers() {
        TcpClient.sendRequest("ACCOUNT_LIST", null, new TcpClient.ResponseCallback() {
            @Override public void onSuccess(JSONObject response) {
                if (isFinishing()) return;
                JSONArray rows = response.optJSONArray("data");
                List<User> accounts = new ArrayList<>();
                for (int i = 0; rows != null && i < rows.length(); i++) {
                    JSONObject row = rows.optJSONObject(i);
                    User account = new User();
                    account.setId(row.optInt("id"));
                    account.setFullName(row.optString("fullName"));
                    account.setEmail(row.optString("email"));
                    account.setPhone(row.optString("phone"));
                    account.setRole(row.optString("role"));
                    account.setLocked(row.optBoolean("isLocked"));
                    accounts.add(account);
                }
                count.setText("Danh sách tài khoản (" + accounts.size() + ")");
                users.setAdapter(new UserAdapter(AdminManageUsersActivity.this, accounts,
                        AdminManageUsersActivity.this::showActions));
            }

            @Override public void onError(String message) {
                count.setText(message);
            }
        });
    }

    private void showActions(User account) {
        if (account.getId() == session.getUserId() || User.ROLE_OWNER.equals(account.getRole())) return;
        boolean locked = !account.isLocked();
        AlertDialog.Builder actions = new AlertDialog.Builder(this)
                .setTitle(account.getFullName())
                .setMessage(locked ? "Khóa tài khoản và thu hồi phiên đang hoạt động?" : "Mở khóa tài khoản?")
                .setPositiveButton(locked ? "Khóa" : "Mở khóa", (dialog, which) ->
                        update("ACCOUNT_SET_LOCK", account.getId(), "locked", locked))
                .setNegativeButton("Quay lại", null);
        if (User.ROLE_OWNER.equals(session.getRole()) && !User.ROLE_PATIENT.equals(account.getRole())) {
            actions.setNeutralButton("Đổi vai trò", (dialog, which) ->
                    new AlertDialog.Builder(this).setTitle("Vai trò của " + account.getFullName())
                            .setItems(ROLE_LABELS, (roles, index) ->
                                    update("ACCOUNT_SET_ROLE", account.getId(), "role", ROLE_CODES[index]))
                            .setNegativeButton("Hủy", null)
                            .show());
        }
        actions.show();
    }

    private void update(String action, int id, String key, Object value) {
        JSONObject request = new JSONObject();
        try {
            request.put("accountId", id);
            request.put(key, value);
        } catch (JSONException e) {
            Toast.makeText(this, "Không thể gửi thay đổi.", Toast.LENGTH_SHORT).show();
            return;
        }
        TcpClient.sendRequest(action, request, new TcpClient.ResponseCallback() {
            @Override public void onSuccess(JSONObject response) { loadUsers(); }
            @Override public void onError(String message) {
                Toast.makeText(AdminManageUsersActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }
}
