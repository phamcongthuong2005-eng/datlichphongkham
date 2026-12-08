package com.phongkham.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.phongkham.app.R;
import com.phongkham.app.activities.admin.AdminMainActivity;
import com.phongkham.app.activities.doctor.DoctorMainActivity;
import com.phongkham.app.activities.patient.PatientMainActivity;
import com.phongkham.app.activities.staff.StaffMainActivity;
import com.phongkham.app.database.AuditLogDao;
import com.phongkham.app.database.UserDao;
import com.phongkham.app.models.User;
import com.phongkham.app.network.TcpClient;
import com.phongkham.app.utils.SessionManager;

import org.json.JSONObject;

public class AuthActivity extends AppCompatActivity {
    private boolean isLoginMode = true;
    private UserDao userDao;
    private AuditLogDao auditLogDao;
    private SessionManager sessionManager;

    private TextView tvAuthTitle, tvAuthSubtitle, tvTcpServerConfig, tvForgotPassword, tvSwitchAuthMode;
    private LinearLayout layoutFullName;
    private EditText etFullName, etAccount, etPassword;
    private EditText etRegisterPhone, etAddress, etEmergencyContact;
    private Button btnSubmitAuth;
    private Button btnQuickPatient, btnQuickDoctor, btnQuickStaff, btnQuickNurse, btnQuickAdmin, btnQuickOwner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth);

        TcpClient.init(this);
        userDao = new UserDao(this);
        auditLogDao = new AuditLogDao(this);
        sessionManager = new SessionManager(this);

        initViews();
        setupListeners();
    }

    private void initViews() {
        tvAuthTitle = findViewById(R.id.tvAuthTitle);
        tvAuthSubtitle = findViewById(R.id.tvAuthSubtitle);
        tvTcpServerConfig = findViewById(R.id.tvTcpServerConfig);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);
        tvSwitchAuthMode = findViewById(R.id.tvSwitchAuthMode);
        layoutFullName = findViewById(R.id.layoutFullName);
        etFullName = findViewById(R.id.etFullName);
        etRegisterPhone = findViewById(R.id.etRegisterPhone);
        etAddress = findViewById(R.id.etAddress);
        etEmergencyContact = findViewById(R.id.etEmergencyContact);
        etAccount = findViewById(R.id.etAccount);
        etPassword = findViewById(R.id.etPassword);
        btnSubmitAuth = findViewById(R.id.btnSubmitAuth);

        btnQuickPatient = findViewById(R.id.btnQuickPatient);
        btnQuickDoctor = findViewById(R.id.btnQuickDoctor);
        btnQuickStaff = findViewById(R.id.btnQuickStaff);
        btnQuickNurse = findViewById(R.id.btnQuickNurse);
        btnQuickAdmin = findViewById(R.id.btnQuickAdmin);
        btnQuickOwner = findViewById(R.id.btnQuickOwner);

        updateTcpServerLabel();
    }

    private void updateTcpServerLabel() {
        if (tvTcpServerConfig != null) {
            tvTcpServerConfig.setText("🌐 Server TCP: " + TcpClient.getServerDisplay() + "  (Cấu hình IP)");
        }
    }

    private void setupListeners() {
        if (tvTcpServerConfig != null) {
            tvTcpServerConfig.setOnClickListener(v -> showTcpConfigDialog());
        }
        btnQuickPatient.setOnClickListener(v -> fillDemoAccount("benhnhan@gmail.com", "123456"));
        btnQuickDoctor.setOnClickListener(v -> fillDemoAccount("bacsi@gmail.com", "123456"));
        btnQuickStaff.setOnClickListener(v -> fillDemoAccount("letan@gmail.com", "123456"));
        if (btnQuickNurse != null) {
            btnQuickNurse.setOnClickListener(v -> fillDemoAccount("letan2@gmail.com", "123456"));
        }
        btnQuickAdmin.setOnClickListener(v -> fillDemoAccount("admin@gmail.com", "123456"));
        if (btnQuickOwner != null) {
            btnQuickOwner.setOnClickListener(v -> fillDemoAccount("chuphongkham@gmail.com", "123456"));
        }

        tvSwitchAuthMode.setOnClickListener(v -> toggleAuthMode());
        btnSubmitAuth.setOnClickListener(v -> handleAuthSubmit());
        tvForgotPassword.setOnClickListener(v -> showForgotPasswordDialog());
    }

    private void showTcpConfigDialog() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (18 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);

        TextView tvHint = new TextView(this);
        tvHint.setText("• Máy ảo Android Emulator: nhập 10.0.2.2\n• Điện thoại thật cùng Wi-Fi: nhập IP LAN trên cửa sổ Server (vd: 192.168.1.x)");
        tvHint.setTextSize(12f);
        container.addView(tvHint);

        EditText etIp = new EditText(this);
        etIp.setHint("Địa chỉ IP Server (vd: 10.0.2.2)");
        etIp.setText(TcpClient.SERVER_IP);
        container.addView(etIp);

        EditText etPort = new EditText(this);
        etPort.setHint("Port Socket (mặc định: 8888)");
        etPort.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        etPort.setText(String.valueOf(TcpClient.SERVER_PORT));
        container.addView(etPort);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Cấu hình địa chỉ Server TCP/IP")
                .setView(container)
                .setPositiveButton("Lưu cấu hình", (d, w) -> {
                    String ip = etIp.getText().toString().trim();
                    int port = 8888;
                    try { port = Integer.parseInt(etPort.getText().toString().trim()); } catch (Exception ignored) {}
                    TcpClient.setServerConfig(this, ip, port);
                    updateTcpServerLabel();
                    Toast.makeText(this, "Đã lưu Server TCP: " + TcpClient.getServerDisplay(), Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton("Kiểm tra kết nối (PING)", null)
                .setNegativeButton("Đóng", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button btnPing = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
            btnPing.setOnClickListener(v -> {
                String ip = etIp.getText().toString().trim();
                int port = 8888;
                try { port = Integer.parseInt(etPort.getText().toString().trim()); } catch (Exception ignored) {}
                TcpClient.setServerConfig(this, ip, port);
                updateTcpServerLabel();
                btnPing.setEnabled(false);
                btnPing.setText("Đang PING...");
                TcpClient.ping(new TcpClient.ResponseCallback() {
                    @Override
                    public void onSuccess(JSONObject response) {
                        btnPing.setEnabled(true);
                        btnPing.setText("Kiểm tra kết nối (PING)");
                        Toast.makeText(AuthActivity.this,
                                "✅ KẾT NỐI THÀNH CÔNG!\nIP Server LAN: " + response.optString("serverIp") + ":" + response.optInt("port"),
                                Toast.LENGTH_LONG).show();
                    }

                    @Override
                    public void onError(String errorMessage) {
                        btnPing.setEnabled(true);
                        btnPing.setText("Kiểm tra kết nối (PING)");
                        Toast.makeText(AuthActivity.this, "❌ " + errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
            });
        });
        dialog.show();
    }

    private void fillDemoAccount(String account, String pass) {
        if (!isLoginMode) toggleAuthMode();
        etAccount.setText(account);
        etPassword.setText(pass);
    }

    private void toggleAuthMode() {
        isLoginMode = !isLoginMode;
        if (isLoginMode) {
            tvAuthTitle.setText("Phòng Khám Lê Lợi");
            tvAuthSubtitle.setText("Chuyên Khoa Cơ Xương Khớp & Cột Sống");
            layoutFullName.setVisibility(View.GONE);
            tvForgotPassword.setVisibility(View.VISIBLE);
            btnSubmitAuth.setText("ĐĂNG NHẬP");
            tvSwitchAuthMode.setText("Chưa có tài khoản? Đăng ký ngay");
        } else {
            tvAuthTitle.setText("Đăng Ký Khám Bệnh");
            tvAuthSubtitle.setText("Tạo hồ sơ bệnh nhân cơ xương khớp để đặt lịch");
            layoutFullName.setVisibility(View.VISIBLE);
            tvForgotPassword.setVisibility(View.GONE);
            btnSubmitAuth.setText("ĐĂNG KÝ");
            tvSwitchAuthMode.setText("Đã có tài khoản? Đăng nhập ngay");
        }
    }

    private void handleAuthSubmit() {
        String account = etAccount.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (account.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin tài khoản và mật khẩu!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isLoginMode) {
            btnSubmitAuth.setEnabled(false);
            btnSubmitAuth.setText("ĐANG KẾT NỐI TCP...");

            JSONObject loginData = new JSONObject();
            try {
                loginData.put("account", account);
                loginData.put("password", password);
            } catch (Exception ignored) {}

            TcpClient.sendRequest("LOGIN", loginData, new TcpClient.ResponseCallback() {
                @Override
                public void onSuccess(JSONObject response) {
                    if (isFinishing() || isDestroyed()) return;
                    btnSubmitAuth.setEnabled(true);
                    btnSubmitAuth.setText("ĐĂNG NHẬP");
                    JSONObject userObj = response.optJSONObject("user");
                    if (userObj != null) {
                        User user = new User();
                        user.setId(userObj.optInt("id"));
                        user.setFullName(userObj.optString("fullName"));
                        user.setEmail(userObj.optString("email"));
                        user.setPhone(userObj.optString("phone"));
                        user.setRole(userObj.optString("role"));
                        user.setAddress(userObj.optString("address"));
                        user.setEmergencyContactPhone(userObj.optString("emergencyContactPhone"));
                        user.setLocked(userObj.optBoolean("isLocked", false));

                        sessionManager.createLoginSession(user);
                        Toast.makeText(AuthActivity.this, "✅ [TCP] Xin chào " + user.getFullName(), Toast.LENGTH_SHORT).show();
                        navigateToRoleHome(user.getRole());
                    } else {
                        Toast.makeText(AuthActivity.this, "Phản hồi dữ liệu người dùng không hợp lệ!", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onError(String errorMessage) {
                    if (isFinishing() || isDestroyed()) return;
                    btnSubmitAuth.setEnabled(true);
                    btnSubmitAuth.setText("ĐĂNG NHẬP");
                    showTcpErrorDialog(errorMessage);
                }
            });
        } else {
            String fullName = etFullName.getText().toString().trim();
            String phone = etRegisterPhone != null ? etRegisterPhone.getText().toString().trim() : "";
            String address = etAddress != null ? etAddress.getText().toString().trim() : "";
            String emergencyContact = etEmergencyContact != null ? etEmergencyContact.getText().toString().trim() : "";

            if (fullName.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập họ và tên của bạn!", Toast.LENGTH_SHORT).show();
                return;
            }

            if (phone.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập số điện thoại của bạn!", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!phone.matches("^(0|\\+84)[35789][0-9]{8}$")) {
                Toast.makeText(this, "Số điện thoại không hợp lệ! Vui lòng nhập đúng 10 số (bắt đầu bằng 03, 05, 07, 08, 09)", Toast.LENGTH_LONG).show();
                return;
            }

            if (address.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập địa chỉ nơi ở của bạn!", Toast.LENGTH_SHORT).show();
                return;
            }

            if (emergencyContact.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập thông tin người thân liên hệ khi khẩn cấp!", Toast.LENGTH_SHORT).show();
                return;
            }

            btnSubmitAuth.setEnabled(false);
            btnSubmitAuth.setText("ĐANG GỬI TCP...");

            JSONObject regData = new JSONObject();
            try {
                regData.put("fullName", fullName);
                regData.put("phone", phone);
                regData.put("email", account.contains("@") ? account : (phone + "@gmail.com"));
                regData.put("address", address);
                regData.put("emergencyContactPhone", emergencyContact);
                regData.put("password", password);
            } catch (Exception ignored) {}

            TcpClient.sendRequest("REGISTER", regData, new TcpClient.ResponseCallback() {
                @Override
                public void onSuccess(JSONObject response) {
                    if (isFinishing() || isDestroyed()) return;
                    btnSubmitAuth.setEnabled(true);
                    btnSubmitAuth.setText("ĐĂNG KÝ");
                    JSONObject userObj = response.optJSONObject("user");
                    if (userObj != null) {
                        User newUser = new User();
                        newUser.setId(userObj.optInt("id"));
                        newUser.setFullName(userObj.optString("fullName"));
                        newUser.setEmail(userObj.optString("email"));
                        newUser.setPhone(userObj.optString("phone"));
                        newUser.setRole(userObj.optString("role", User.ROLE_PATIENT));
                        newUser.setAddress(userObj.optString("address"));
                        newUser.setEmergencyContactPhone(userObj.optString("emergencyContactPhone"));

                        sessionManager.createLoginSession(newUser);
                        Toast.makeText(AuthActivity.this, "✅ [TCP] Đăng ký thành công! Chào mừng " + newUser.getFullName(), Toast.LENGTH_SHORT).show();
                        navigateToRoleHome(User.ROLE_PATIENT);
                    }
                }

                @Override
                public void onError(String errorMessage) {
                    if (isFinishing() || isDestroyed()) return;
                    btnSubmitAuth.setEnabled(true);
                    btnSubmitAuth.setText("ĐĂNG KÝ");
                    showTcpErrorDialog(errorMessage);
                }
            });
        }
    }

    private void showTcpErrorDialog(String errorMessage) {
        if (errorMessage != null && errorMessage.contains("Không thể kết nối Server TCP")) {
            new AlertDialog.Builder(this)
                    .setTitle("⚠️ Mất kết nối Server TCP")
                    .setMessage(errorMessage + "\n\nHướng dẫn:\n1. Chạy file server\\RunServer.bat trên máy tính.\n2. Nhấn 'Cấu hình IP' nếu bạn đang chạy trên điện thoại thật.")
                    .setPositiveButton("Cấu hình IP", (d, w) -> showTcpConfigDialog())
                    .setNegativeButton("Đóng", null)
                    .show();
        } else {
            Toast.makeText(this, errorMessage != null ? errorMessage : "Lỗi xác thực!", Toast.LENGTH_LONG).show();
        }
    }

    private void fallbackLocalLogin(String account, String password) {
        User user = userDao.login(account, password);
        if (user == null) {
            Toast.makeText(this, "Tài khoản hoặc mật khẩu không chính xác!", Toast.LENGTH_SHORT).show();
            return;
        }
        if (user.isLocked()) {
            Toast.makeText(this, "Tài khoản này đã bị khóa bởi Quản trị viên!", Toast.LENGTH_LONG).show();
            return;
        }

        sessionManager.createLoginSession(user);
        auditLogDao.log(user.getId(), user.getFullName(), user.getRole(), "ĐĂNG NHẬP", "Đăng nhập thành công vào hệ thống");
        Toast.makeText(this, "Xin chào, " + user.getFullName() + "!", Toast.LENGTH_SHORT).show();
        navigateToRoleHome(user.getRole());
    }

    private void fallbackLocalRegister(String fullName, String phone, String address, String emergencyContact, String account, String password) {
        User newUser = new User();
        newUser.setFullName(fullName);
        newUser.setPhone(phone);
        if (account.contains("@")) {
            newUser.setEmail(account);
        } else {
            newUser.setEmail(phone + "@gmail.com");
        }
        newUser.setAddress(address);
        newUser.setEmergencyContactPhone(emergencyContact);
        newUser.setPassword(password);
        newUser.setRole(User.ROLE_PATIENT);

        boolean success = userDao.register(newUser);
        if (success) {
            sessionManager.createLoginSession(newUser);
            auditLogDao.log(newUser.getId(), newUser.getFullName(), newUser.getRole(), "ĐĂNG KÝ", "Đăng ký tài khoản bệnh nhân mới thành công");
            Toast.makeText(this, "Đăng ký tài khoản thành công! Chào mừng " + newUser.getFullName(), Toast.LENGTH_SHORT).show();
            navigateToRoleHome(User.ROLE_PATIENT);
        } else {
            Toast.makeText(this, "Số điện thoại hoặc Email đã tồn tại trong hệ thống!", Toast.LENGTH_SHORT).show();
        }
    }

    private void showForgotPasswordDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Quên mật khẩu / Đặt lại mật khẩu");

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_forgot_password, null);
        EditText etResetAccount = view.findViewById(R.id.etResetAccount);
        EditText etNewPass = view.findViewById(R.id.etNewPass);
        builder.setView(view);

        builder.setPositiveButton("Cập nhật mật khẩu", (dialog, which) -> {
            String acc = etResetAccount.getText().toString().trim();
            String nPass = etNewPass.getText().toString().trim();
            if (acc.isEmpty() || nPass.isEmpty()) {
                Toast.makeText(AuthActivity.this, "Vui lòng nhập đầy đủ thông tin!", Toast.LENGTH_SHORT).show();
                return;
            }
            boolean ok = userDao.resetPasswordByPhoneOrEmail(acc, nPass);
            if (ok) {
                Toast.makeText(AuthActivity.this, "Đặt lại mật khẩu thành công! Hãy đăng nhập lại.", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(AuthActivity.this, "Không tìm thấy tài khoản với Email/SĐT này!", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Hủy", null);
        builder.show();
    }

    private void navigateToRoleHome(String role) {
        Intent intent;
        switch (role) {
            case User.ROLE_DOCTOR:
                intent = new Intent(this, DoctorMainActivity.class);
                break;
            case User.ROLE_STAFF:
                intent = new Intent(this, StaffMainActivity.class);
                break;
            case User.ROLE_NURSE:
                intent = new Intent(this, com.phongkham.app.activities.staff.NurseMainActivity.class);
                break;
            case User.ROLE_ADMIN:
                intent = new Intent(this, AdminMainActivity.class);
                break;
            case User.ROLE_OWNER:
                intent = new Intent(this, com.phongkham.app.activities.owner.OwnerMainActivity.class);
                break;
            default:
                intent = new Intent(this, PatientMainActivity.class);
                break;
        }
        startActivity(intent);
        finish();
    }
}
