package com.phongkham.app.activities.owner;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.phongkham.app.R;
import com.phongkham.app.activities.AuthActivity;
import com.phongkham.app.activities.admin.AdminConfigSlotsActivity;
import com.phongkham.app.network.TcpClient;
import com.phongkham.app.utils.DateTimeUtils;
import com.phongkham.app.utils.SessionManager;

import org.json.JSONObject;

public class OwnerMainActivity extends AppCompatActivity {
    private SessionManager sessionManager;

    private TextView tvOwnerHeaderName;
    private ImageView ivOwnerLogout;
    private TextView tvOwnerTotalRevenue, tvRevenueConsultation, tvRevenueMedicine, tvRevenueProcedure;
    private TextView tvDoctorPayoutTotal, tvNetProfit;
    private CardView cardOwnerDoctorIncome, cardOwnerPatientFinance, cardOwnerFinancialReport, cardOwnerStaffSchedule, cardOwnerSettings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_main);

        TcpClient.init(this);
        sessionManager = new SessionManager(this);

        initViews();
        loadFinancialStats();
        setupListeners();
    }

    private void initViews() {
        tvOwnerHeaderName = findViewById(R.id.tvOwnerHeaderName);
        ivOwnerLogout = findViewById(R.id.ivOwnerLogout);

        tvOwnerTotalRevenue = findViewById(R.id.tvOwnerTotalRevenue);
        tvRevenueConsultation = findViewById(R.id.tvRevenueConsultation);
        tvRevenueMedicine = findViewById(R.id.tvRevenueMedicine);
        tvRevenueProcedure = findViewById(R.id.tvRevenueProcedure);
        tvDoctorPayoutTotal = findViewById(R.id.tvDoctorPayoutTotal);
        tvNetProfit = findViewById(R.id.tvNetProfit);

        cardOwnerDoctorIncome = findViewById(R.id.cardOwnerDoctorIncome);
        cardOwnerPatientFinance = findViewById(R.id.cardOwnerPatientFinance);
        cardOwnerFinancialReport = findViewById(R.id.cardOwnerFinancialReport);
        cardOwnerStaffSchedule = findViewById(R.id.cardOwnerStaffSchedule);
        cardOwnerSettings = findViewById(R.id.cardOwnerSettings);

        String name = sessionManager.getFullName();
        if (name == null || name.isEmpty()) name = "Chủ Phòng Khám Lê Lợi";
        tvOwnerHeaderName.setText("Xin chào, " + name);
    }

    private void loadFinancialStats() {
        TcpClient.sendRequest("GET_OWNER_STATS", new JSONObject(), new TcpClient.ResponseCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                if (isFinishing() || isDestroyed()) return;
                double revenue = response.optDouble("totalRevenue", 0);
                double consultation = response.optDouble("consultationRevenue", 0);
                double medicine = response.optDouble("medicineRevenue", 0);
                double procedure = response.optDouble("procedureRevenue", 0);
                double doctorPayout = consultation * 0.70;
                double netProfit = revenue - doctorPayout;

                tvOwnerTotalRevenue.setText(DateTimeUtils.formatCurrency(revenue));
                tvRevenueConsultation.setText(DateTimeUtils.formatCurrency(consultation));
                tvRevenueMedicine.setText(DateTimeUtils.formatCurrency(medicine));
                tvRevenueProcedure.setText(DateTimeUtils.formatCurrency(procedure));
                tvDoctorPayoutTotal.setText(DateTimeUtils.formatCurrency(doctorPayout));
                tvNetProfit.setText(DateTimeUtils.formatCurrency(netProfit));
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(OwnerMainActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupListeners() {
        cardOwnerDoctorIncome.setOnClickListener(v -> {
            startActivity(new Intent(OwnerMainActivity.this, OwnerDoctorIncomeActivity.class));
        });

        cardOwnerPatientFinance.setOnClickListener(v -> {
            startActivity(new Intent(OwnerMainActivity.this, OwnerPatientFinanceActivity.class));
        });

        cardOwnerFinancialReport.setOnClickListener(v -> {
            startActivity(new Intent(OwnerMainActivity.this, OwnerFinancialReportActivity.class));
        });

        cardOwnerStaffSchedule.setOnClickListener(v -> {
            startActivity(new Intent(OwnerMainActivity.this, OwnerStaffScheduleActivity.class));
        });

        cardOwnerSettings.setOnClickListener(v -> {
            startActivity(new Intent(OwnerMainActivity.this, AdminConfigSlotsActivity.class));
        });

        ivOwnerLogout.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Đăng xuất")
                    .setMessage("Bạn có chắc chắn muốn đăng xuất tài khoản Chủ phòng khám?")
                    .setPositiveButton("Đăng xuất", (dialog, which) -> {
                        sessionManager.logout();
                        startActivity(new Intent(OwnerMainActivity.this, AuthActivity.class));
                        finish();
                    })
                    .setNegativeButton("Hủy", null)
                    .show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadFinancialStats();
    }
}
