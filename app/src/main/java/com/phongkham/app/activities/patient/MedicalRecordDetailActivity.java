package com.phongkham.app.activities.patient;

import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.phongkham.app.R;
import com.phongkham.app.adapters.PrescriptionAdapter;
import com.phongkham.app.models.Appointment;
import com.phongkham.app.models.MedicalRecord;
import com.phongkham.app.models.PrescriptionItem;
import com.phongkham.app.network.TcpClient;
import com.phongkham.app.network.TcpJsonParser;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class MedicalRecordDetailActivity extends AppCompatActivity {
    private ImageView ivBack;
    private TextView tvRecordCode, tvRecordDoctor, tvRecordDate, tvSymptomsDetail, tvDiagnosisDetail, tvTestsDetail, tvDoctorNotes, tvFollowUpDate;
    private RecyclerView rvPrescription;
    private Button btnDownloadRecordFile;

    private Appointment appointment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medical_record_detail);

        TcpClient.init(this);
        appointment = (Appointment) getIntent().getSerializableExtra("appointment");

        initViews();
        loadMedicalRecord();
    }

    private void initViews() {
        ivBack = findViewById(R.id.ivBack);
        tvRecordCode = findViewById(R.id.tvRecordCode);
        tvRecordDoctor = findViewById(R.id.tvRecordDoctor);
        tvRecordDate = findViewById(R.id.tvRecordDate);
        tvSymptomsDetail = findViewById(R.id.tvSymptomsDetail);
        tvDiagnosisDetail = findViewById(R.id.tvDiagnosisDetail);
        tvTestsDetail = findViewById(R.id.tvTestsDetail);
        tvDoctorNotes = findViewById(R.id.tvDoctorNotes);
        tvFollowUpDate = findViewById(R.id.tvFollowUpDate);
        rvPrescription = findViewById(R.id.rvPrescription);
        btnDownloadRecordFile = findViewById(R.id.btnDownloadRecordFile);

        ivBack.setOnClickListener(v -> finish());
        rvPrescription.setLayoutManager(new LinearLayoutManager(this));

        if (btnDownloadRecordFile != null) {
            btnDownloadRecordFile.setOnClickListener(v -> downloadRecordFileFromServer());
        }
    }

    private void loadMedicalRecord() {
        if (appointment == null) return;

        tvRecordCode.setText("Mã khám: " + appointment.getAppointmentCode());
        tvRecordDoctor.setText("Bác sĩ khám: " + appointment.getDoctorName() + " (" + appointment.getSpecialtyName() + ")");
        tvRecordDate.setText("Ngày khám: " + appointment.getAppointmentDate() + " (" + appointment.getTimeSlot() + ")");

        JSONObject req = new JSONObject();
        try { req.put("appointmentId", appointment.getId()); } catch (Exception ignored) {}

        TcpClient.sendRequest("GET_MEDICAL_RECORD", req, new TcpClient.ResponseCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                if (isFinishing() || isDestroyed()) return;
                MedicalRecord record = TcpJsonParser.parseMedicalRecord(response.optJSONObject("data"));
                if (record != null) {
                    tvSymptomsDetail.setText("Triệu chứng: " + (!record.getSymptoms().isEmpty() ? record.getSymptoms() : appointment.getSymptoms()));
                    tvDiagnosisDetail.setText("Chẩn đoán: " + (!record.getDiagnosis().isEmpty() ? record.getDiagnosis() : "Chưa có chẩn đoán"));
                    tvTestsDetail.setText("Chỉ định xét nghiệm: " + (!record.getTestsRequired().isEmpty() ? record.getTestsRequired() : "Không có"));
                    tvDoctorNotes.setText("Lời dặn bác sĩ: " + (!record.getNotes().isEmpty() ? record.getNotes() : "Tuân thủ hướng dẫn dùng thuốc."));
                    tvFollowUpDate.setText("Tái khám: " + (!record.getFollowUpDate().isEmpty() ? record.getFollowUpDate() : "Khi có triệu chứng bất thường"));

                    List<PrescriptionItem> items = record.getPrescriptionItems();
                    rvPrescription.setAdapter(new PrescriptionAdapter(MedicalRecordDetailActivity.this, items));
                }
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                tvSymptomsDetail.setText("Triệu chứng: " + appointment.getSymptoms());
                tvDiagnosisDetail.setText("Chẩn đoán: Chưa có kết quả từ bác sĩ");
                tvTestsDetail.setText("Chỉ định: " + errorMessage);
                tvDoctorNotes.setText("Lời dặn: Vui lòng chờ bác sĩ hoàn tất khám.");
                tvFollowUpDate.setText("Tái khám: Chưa hẹn");
                rvPrescription.setAdapter(new PrescriptionAdapter(MedicalRecordDetailActivity.this, new ArrayList<>()));
            }
        });
    }

    private void downloadRecordFileFromServer() {
        if (appointment == null) return;
        btnDownloadRecordFile.setEnabled(false);
        btnDownloadRecordFile.setText("ĐANG NHẬN FILE TỪ SERVER TCP...");

        JSONObject req = new JSONObject();
        try { req.put("appointmentId", appointment.getId()); } catch (Exception ignored) {}

        File exportDir = new File(getFilesDir(), "tcp_downloads");
        TcpClient.downloadFile("DOWNLOAD_RECORD_FILE", req, exportDir, new TcpClient.FileCallback() {
            @Override
            public void onSuccess(File file) {
                if (isFinishing() || isDestroyed()) return;
                btnDownloadRecordFile.setEnabled(true);
                btnDownloadRecordFile.setText("📥 Tải Phiếu Khám (.TXT) Qua Socket TCP");

                String content = readFileText(file);
                new AlertDialog.Builder(MedicalRecordDetailActivity.this)
                        .setTitle("✅ Đã nhận FILE qua TCP Socket")
                        .setMessage("Tên file: " + file.getName() + "\nDung lượng: " + file.length() + " bytes\nLưu tại: " + file.getAbsolutePath() + "\n\n--- NỘI DUNG FILE ---\n" + content)
                        .setPositiveButton("Đóng", null)
                        .show();
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                btnDownloadRecordFile.setEnabled(true);
                btnDownloadRecordFile.setText("📥 Tải Phiếu Khám (.TXT) Qua Socket TCP");
                Toast.makeText(MedicalRecordDetailActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private String readFileText(File file) {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
        } catch (Exception e) {
            return "(Không đọc được nội dung file)";
        }
        return sb.toString();
    }
}
