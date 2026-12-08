package com.phongkham.app.activities.owner;

import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.phongkham.app.R;
import com.phongkham.app.network.TcpClient;
import com.phongkham.app.utils.DateTimeUtils;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class OwnerFinancialReportActivity extends AppCompatActivity {
    private ImageView ivBack;
    private TextView tvReportRevenueTotal, tvReportDoctorPayout, tvReportNetProfit;
    private TextView tvBreakdownConsultation, tvBreakdownMedicine, tvBreakdownProcedure;
    private ProgressBar pbConsultation, pbMedicine, pbProcedure;
    private TextView tvStatCompleted, tvStatCancelled, tvStatNoShow;
    private Button btnExportReport;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_financial_report);

        TcpClient.init(this);
        initViews();
        loadReportData();
    }

    private void initViews() {
        ivBack = findViewById(R.id.ivBack);
        tvReportRevenueTotal = findViewById(R.id.tvReportRevenueTotal);
        tvReportDoctorPayout = findViewById(R.id.tvReportDoctorPayout);
        tvReportNetProfit = findViewById(R.id.tvReportNetProfit);

        tvBreakdownConsultation = findViewById(R.id.tvBreakdownConsultation);
        tvBreakdownMedicine = findViewById(R.id.tvBreakdownMedicine);
        tvBreakdownProcedure = findViewById(R.id.tvBreakdownProcedure);

        pbConsultation = findViewById(R.id.pbConsultation);
        pbMedicine = findViewById(R.id.pbMedicine);
        pbProcedure = findViewById(R.id.pbProcedure);

        tvStatCompleted = findViewById(R.id.tvStatCompleted);
        tvStatCancelled = findViewById(R.id.tvStatCancelled);
        tvStatNoShow = findViewById(R.id.tvStatNoShow);
        btnExportReport = findViewById(R.id.btnExportReport);

        ivBack.setOnClickListener(v -> finish());
        btnExportReport.setOnClickListener(v -> exportReportFileOverTcp());
    }

    private void loadReportData() {
        TcpClient.sendRequest("GET_OWNER_STATS", new JSONObject(), new TcpClient.ResponseCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                if (isFinishing() || isDestroyed()) return;
                int completed = response.optInt("completedCount", 0);
                int cancelled = response.optInt("cancelledCount", 0);
                int pending = response.optInt("pendingCount", 0);

                tvStatCompleted.setText(completed + " ca");
                tvStatCancelled.setText(cancelled + " ca");
                tvStatNoShow.setText(pending + " ca chờ");

                double totalRevenue = response.optDouble("totalRevenue", 0);
                double consultation = response.optDouble("consultationRevenue", 0);
                double medicine = response.optDouble("medicineRevenue", 0);
                double procedure = response.optDouble("procedureRevenue", 0);

                double doctorPayout = consultation * 0.70;
                double netProfit = totalRevenue - doctorPayout;

                tvReportRevenueTotal.setText(DateTimeUtils.formatCurrency(totalRevenue));
                tvReportDoctorPayout.setText(DateTimeUtils.formatCurrency(doctorPayout));
                tvReportNetProfit.setText(DateTimeUtils.formatCurrency(netProfit));

                int pC = totalRevenue > 0 ? (int) Math.round(consultation * 100 / totalRevenue) : 0;
                int pM = totalRevenue > 0 ? (int) Math.round(medicine * 100 / totalRevenue) : 0;
                int pP = totalRevenue > 0 ? (int) Math.round(procedure * 100 / totalRevenue) : 0;

                tvBreakdownConsultation.setText("• Tiền khám bệnh Cơ Xương Khớp: " + DateTimeUtils.formatCurrency(consultation) + " (" + pC + "%)");
                tvBreakdownMedicine.setText("• Tiền thuốc điều trị: " + DateTimeUtils.formatCurrency(medicine) + " (" + pM + "%)");
                tvBreakdownProcedure.setText("• Tiền thủ thuật & xét nghiệm: " + DateTimeUtils.formatCurrency(procedure) + " (" + pP + "%)");

                pbConsultation.setProgress(pC);
                pbMedicine.setProgress(pM);
                pbProcedure.setProgress(pP);
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(OwnerFinancialReportActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void exportReportFileOverTcp() {
        btnExportReport.setEnabled(false);
        btnExportReport.setText("ĐANG TẢI FILE BÁO CÁO QUA TCP...");

        File exportDir = new File(getFilesDir(), "tcp_reports");
        TcpClient.downloadFile("DOWNLOAD_REPORT_FILE", new JSONObject(), exportDir, new TcpClient.FileCallback() {
            @Override
            public void onSuccess(File file) {
                if (isFinishing() || isDestroyed()) return;
                btnExportReport.setEnabled(true);
                btnExportReport.setText("Xuất Báo Cáo Doanh Thu (.TXT)");

                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line).append("\n");
                } catch (Exception ignored) {}

                new AlertDialog.Builder(OwnerFinancialReportActivity.this)
                        .setTitle("📄 Đã tải File Báo Cáo qua Socket TCP")
                        .setMessage("File: " + file.getName() + " (" + file.length() + " bytes)\nLưu tại: " + file.getAbsolutePath() + "\n\n" + sb.toString())
                        .setPositiveButton("Đóng", null)
                        .show();
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                btnExportReport.setEnabled(true);
                btnExportReport.setText("Xuất Báo Cáo Doanh Thu (.TXT)");
                Toast.makeText(OwnerFinancialReportActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }
}
