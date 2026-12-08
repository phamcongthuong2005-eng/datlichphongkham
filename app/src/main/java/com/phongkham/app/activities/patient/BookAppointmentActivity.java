package com.phongkham.app.activities.patient;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.phongkham.app.R;
import com.phongkham.app.adapters.TimeSlotAdapter;
import com.phongkham.app.business.BusinessRulesValidator;
import com.phongkham.app.models.Doctor;
import com.phongkham.app.models.MedicalRecord;
import com.phongkham.app.models.Specialty;
import com.phongkham.app.models.TimeSlot;
import com.phongkham.app.network.TcpClient;
import com.phongkham.app.network.TcpJsonParser;
import com.phongkham.app.utils.DateTimeUtils;
import com.phongkham.app.utils.SessionManager;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class BookAppointmentActivity extends AppCompatActivity {
    private BusinessRulesValidator rulesValidator;
    private SessionManager sessionManager;

    private ImageView ivBack;
    private Spinner spinnerSpecialty, spinnerDoctor;
    private TextView tvDoctorSummary, tvDoctorWorkingDays;
    private EditText etSelectDate, etSymptoms;
    private RecyclerView rvTimeSlots;
    private Button btnConfirmBooking;

    private android.widget.RadioGroup rgAppointmentType;
    private android.widget.RadioButton rbFirstVisit, rbFollowUp;
    private android.widget.LinearLayout layoutFollowUpDetails;
    private Spinner spinnerOldRecords;
    private TextView tvOldRecordSummary;
    private List<MedicalRecord> oldRecordsList = new ArrayList<>();
    private MedicalRecord selectedOldRecord = null;

    private List<Specialty> specialtyList = new ArrayList<>();
    private List<Doctor> doctorList = new ArrayList<>();
    private List<TimeSlot> slotList = new ArrayList<>();
    private TimeSlotAdapter slotAdapter;

    private Doctor currentSelectedDoctor = null;
    private String selectedDate = "";
    private int preSelectedDoctorId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_book_appointment);

        TcpClient.init(this);
        rulesValidator = new BusinessRulesValidator(this);
        sessionManager = new SessionManager(this);

        preSelectedDoctorId = getIntent().getIntExtra("selectedDoctorId", -1);

        initViews();
        setupSpecialties();
        setupDatePicker();
        setupFollowUpModule();
        setupListeners();
    }

    private void initViews() {
        ivBack = findViewById(R.id.ivBack);
        spinnerSpecialty = findViewById(R.id.spinnerSpecialty);
        spinnerDoctor = findViewById(R.id.spinnerDoctor);
        tvDoctorSummary = findViewById(R.id.tvDoctorSummary);
        tvDoctorWorkingDays = findViewById(R.id.tvDoctorWorkingDays);
        etSelectDate = findViewById(R.id.etSelectDate);
        etSymptoms = findViewById(R.id.etSymptoms);
        rvTimeSlots = findViewById(R.id.rvTimeSlots);
        btnConfirmBooking = findViewById(R.id.btnConfirmBooking);

        rgAppointmentType = findViewById(R.id.rgAppointmentType);
        rbFirstVisit = findViewById(R.id.rbFirstVisit);
        rbFollowUp = findViewById(R.id.rbFollowUp);
        layoutFollowUpDetails = findViewById(R.id.layoutFollowUpDetails);
        spinnerOldRecords = findViewById(R.id.spinnerOldRecords);
        tvOldRecordSummary = findViewById(R.id.tvOldRecordSummary);

        selectedDate = DateTimeUtils.getToday();
        etSelectDate.setText(selectedDate);

        rvTimeSlots.setLayoutManager(new GridLayoutManager(this, 2));
    }

    private void setupSpecialties() {
        TcpClient.sendRequest("GET_SPECIALTIES", new JSONObject(), new TcpClient.ResponseCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                if (isFinishing() || isDestroyed()) return;
                specialtyList = TcpJsonParser.parseSpecialties(response.optJSONArray("data"));
                List<String> specialtyNames = new ArrayList<>();
                specialtyNames.add("--- Tất cả dịch vụ Cơ Xương Khớp ---");
                for (Specialty s : specialtyList) {
                    specialtyNames.add(s.getName());
                }

                ArrayAdapter<String> specAdapter = new ArrayAdapter<>(BookAppointmentActivity.this,
                        android.R.layout.simple_spinner_dropdown_item, specialtyNames);
                spinnerSpecialty.setAdapter(specAdapter);

                spinnerSpecialty.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        if (position == 0) {
                            loadDoctors(0);
                        } else {
                            Specialty selectedSpec = specialtyList.get(position - 1);
                            loadDoctors(selectedSpec.getId());
                        }
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {}
                });
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(BookAppointmentActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void loadDoctors(int specialtyId) {
        JSONObject req = new JSONObject();
        try {
            req.put("keyword", "");
            req.put("specialtyId", specialtyId);
        } catch (Exception ignored) {}

        TcpClient.sendRequest("GET_DOCTORS", req, new TcpClient.ResponseCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                if (isFinishing() || isDestroyed()) return;
                doctorList = TcpJsonParser.parseDoctors(response.optJSONArray("data"));
                List<String> doctorNames = new ArrayList<>();
                int selectIdx = 0;

                for (int i = 0; i < doctorList.size(); i++) {
                    Doctor doc = doctorList.get(i);
                    doctorNames.add(doc.getFullName() + " (" + doc.getSpecialtyName() + ")");
                    if (doc.getId() == preSelectedDoctorId) {
                        selectIdx = i;
                    }
                }

                if (doctorNames.isEmpty()) {
                    doctorNames.add("Không tìm thấy bác sĩ");
                }

                ArrayAdapter<String> docAdapter = new ArrayAdapter<>(BookAppointmentActivity.this,
                        android.R.layout.simple_spinner_dropdown_item, doctorNames);
                spinnerDoctor.setAdapter(docAdapter);
                if (!doctorList.isEmpty()) {
                    spinnerDoctor.setSelection(selectIdx);
                }

                spinnerDoctor.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        if (position < doctorList.size()) {
                            currentSelectedDoctor = doctorList.get(position);
                            updateDoctorInfoCard();
                            loadTimeSlots();
                        }
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {}
                });
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(BookAppointmentActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void updateDoctorInfoCard() {
        if (currentSelectedDoctor != null) {
            tvDoctorSummary.setText("Bác sĩ: " + currentSelectedDoctor.getFullName()
                    + " • Phí khám: " + DateTimeUtils.formatCurrency(currentSelectedDoctor.getConsultationFee()));
            tvDoctorWorkingDays.setText("Lịch trực: " + currentSelectedDoctor.getWorkingDays() + " • " + currentSelectedDoctor.getBio());
        }
    }

    private void setupFollowUpModule() {
        rgAppointmentType.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbFollowUp) {
                layoutFollowUpDetails.setVisibility(View.VISIBLE);
                loadPatientOldRecords();
            } else {
                layoutFollowUpDetails.setVisibility(View.GONE);
                selectedOldRecord = null;
                tvOldRecordSummary.setVisibility(View.GONE);
            }
        });
    }

    private void loadPatientOldRecords() {
        JSONObject req = new JSONObject();
        try { req.put("patientId", sessionManager.getUserId()); } catch (Exception ignored) {}

        TcpClient.sendRequest("GET_PATIENT_RECORDS", req, new TcpClient.ResponseCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                if (isFinishing() || isDestroyed()) return;
                oldRecordsList = TcpJsonParser.parseMedicalRecords(response.optJSONArray("data"));

                List<String> recordLabels = new ArrayList<>();
                if (oldRecordsList.isEmpty()) {
                    recordLabels.add("--- Không tìm thấy hồ sơ cũ (Nhập mới bên dưới) ---");
                    tvOldRecordSummary.setVisibility(View.VISIBLE);
                    tvOldRecordSummary.setText("ℹ️ Chưa có lịch sử hồ sơ bệnh án cũ trên Server. Bạn vẫn có thể điền triệu chứng và ghi chú tái khám ở mục bên dưới.");
                } else {
                    recordLabels.add("--- Chọn bệnh án cũ để đối chiếu & cập nhật ---");
                    for (MedicalRecord mr : oldRecordsList) {
                        recordLabels.add("Hồ sơ #" + mr.getId() + " - Chẩn đoán: " + mr.getDiagnosis() + " (" + mr.getCreatedAt() + ")");
                    }
                }

                ArrayAdapter<String> recordAdapter = new ArrayAdapter<>(BookAppointmentActivity.this,
                        android.R.layout.simple_spinner_dropdown_item, recordLabels);
                spinnerOldRecords.setAdapter(recordAdapter);

                spinnerOldRecords.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        if (position > 0 && position - 1 < oldRecordsList.size()) {
                            selectedOldRecord = oldRecordsList.get(position - 1);
                            tvOldRecordSummary.setVisibility(View.VISIBLE);
                            tvOldRecordSummary.setText("📌 Bệnh án cũ #" + selectedOldRecord.getId() + "\n" +
                                    "• Chẩn đoán: " + selectedOldRecord.getDiagnosis() + "\n" +
                                    "• Triệu chứng trước: " + selectedOldRecord.getSymptoms() + "\n" +
                                    "• Lời dặn/Ghi chú: " + (selectedOldRecord.getNotes() != null ? selectedOldRecord.getNotes() : "Đúng hẹn tái khám"));

                            String currentSymptoms = etSymptoms.getText().toString().trim();
                            if (currentSymptoms.isEmpty()) {
                                etSymptoms.setText("[Tái khám theo hồ sơ #" + selectedOldRecord.getId() + " - " + selectedOldRecord.getDiagnosis() + "]: Tình trạng hiện tại: ");
                                etSymptoms.setSelection(etSymptoms.getText().length());
                            }
                        } else {
                            selectedOldRecord = null;
                        }
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {}
                });
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(BookAppointmentActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupDatePicker() {
        etSelectDate.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            int year = c.get(Calendar.YEAR);
            int month = c.get(Calendar.MONTH);
            int day = c.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog dialog = new DatePickerDialog(this, (view, y, m, d) -> {
                Calendar selectedCal = Calendar.getInstance();
                selectedCal.set(y, m, d);
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                selectedDate = sdf.format(selectedCal.getTime());
                etSelectDate.setText(selectedDate);
                loadTimeSlots();
            }, year, month, day);

            dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            dialog.show();
        });
    }

    private void loadTimeSlots() {
        if (currentSelectedDoctor == null) return;

        JSONObject req = new JSONObject();
        try {
            req.put("doctorId", currentSelectedDoctor.getId());
            req.put("date", selectedDate);
        } catch (Exception ignored) {}

        TcpClient.sendRequest("GET_AVAILABLE_SLOTS", req, new TcpClient.ResponseCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                if (isFinishing() || isDestroyed()) return;
                boolean onLeave = response.optBoolean("isOnLeave", false);
                slotList.clear();
                if (onLeave) {
                    Toast.makeText(BookAppointmentActivity.this,
                            "⚠️ Bác sĩ " + currentSelectedDoctor.getFullName() + " đã đăng ký nghỉ phép ngày " + selectedDate + "!\nVui lòng chọn ngày khám khác.",
                            Toast.LENGTH_LONG).show();
                } else {
                    slotList = TcpJsonParser.parseTimeSlots(response.optJSONArray("data"));
                }
                slotAdapter = new TimeSlotAdapter(BookAppointmentActivity.this, slotList, slot -> {});
                rvTimeSlots.setAdapter(slotAdapter);
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                slotList.clear();
                slotAdapter = new TimeSlotAdapter(BookAppointmentActivity.this, slotList, slot -> {});
                rvTimeSlots.setAdapter(slotAdapter);
                Toast.makeText(BookAppointmentActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setupListeners() {
        ivBack.setOnClickListener(v -> finish());
        btnConfirmBooking.setOnClickListener(v -> handleConfirmBooking());
    }

    private void handleConfirmBooking() {
        if (currentSelectedDoctor == null) {
            Toast.makeText(this, "Vui lòng chọn bác sĩ khám!", Toast.LENGTH_SHORT).show();
            return;
        }

        TimeSlot selectedSlot = slotAdapter != null ? slotAdapter.getSelectedSlot() : null;
        if (selectedSlot == null) {
            Toast.makeText(this, "Vui lòng chọn 1 khung giờ khám còn trống!", Toast.LENGTH_SHORT).show();
            return;
        }

        String symptoms = etSymptoms.getText().toString().trim();
        if (symptoms.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập triệu chứng hoặc lý do khám!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (rulesValidator.isPastDateTime(selectedDate, selectedSlot.getSlotTime())) {
            Toast.makeText(this, "Không thể đặt lịch cho khung giờ đã trôi qua trong quá khứ!", Toast.LENGTH_LONG).show();
            return;
        }

        int patientId = sessionManager.getUserId();
        boolean isFollowUp = rbFollowUp != null && rbFollowUp.isChecked();
        String apptType = isFollowUp ? "Tái khám" : "Khám lần đầu";

        JSONObject bookData = new JSONObject();
        try {
            bookData.put("patientId", patientId);
            bookData.put("patientName", sessionManager.getFullName());
            bookData.put("doctorId", currentSelectedDoctor.getId());
            bookData.put("doctorName", currentSelectedDoctor.getFullName());
            bookData.put("specialtyName", currentSelectedDoctor.getSpecialtyName());
            bookData.put("appointmentDate", selectedDate);
            bookData.put("timeSlot", selectedSlot.getSlotTime());
            bookData.put("symptoms", symptoms);
            bookData.put("appointmentType", apptType);
            if (selectedOldRecord != null) {
                bookData.put("previousRecordId", selectedOldRecord.getId());
            }
            bookData.put("fee", currentSelectedDoctor.getConsultationFee());
        } catch (Exception ignored) {}

        btnConfirmBooking.setEnabled(false);
        btnConfirmBooking.setText("ĐANG GỬI GÓI TIN TCP...");

        TcpClient.sendRequest("BOOK_APPOINTMENT", bookData, new TcpClient.ResponseCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                if (isFinishing() || isDestroyed()) return;
                btnConfirmBooking.setEnabled(true);
                btnConfirmBooking.setText("XÁC NHẬN ĐẶT LỊCH");
                String code = response.optString("appointmentCode", DateTimeUtils.generateAppointmentCode());
                showSuccessBookingDialog(code, currentSelectedDoctor.getFullName(), selectedDate, selectedSlot.getSlotTime());
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                btnConfirmBooking.setEnabled(true);
                btnConfirmBooking.setText("XÁC NHẬN ĐẶT LỊCH");
                new AlertDialog.Builder(BookAppointmentActivity.this)
                        .setTitle("⚠️ Đặt lịch qua TCP Socket thất bại")
                        .setMessage(errorMessage)
                        .setPositiveButton("Đóng", null)
                        .show();
            }
        });
    }

    private void showSuccessBookingDialog(String code, String doctorName, String date, String timeSlot) {
        new AlertDialog.Builder(this)
                .setTitle("🎉 Đặt Lịch Khám Thành Công!")
                .setMessage("• Mã lịch hẹn: " + code + "\n" +
                        "• Bác sĩ: " + doctorName + "\n" +
                        "• Ngày khám: " + date + "\n" +
                        "• Khung giờ: " + timeSlot + "\n\n" +
                        "[Giao thức TCP/IP]: Server (" + TcpClient.getServerDisplay() + ") đã tiếp nhận, kiểm tra lịch trống và cấp mã số thành công!")
                .setPositiveButton("Xem lịch hẹn của tôi", (dialog, which) -> finish())
                .setCancelable(false)
                .show();
    }
}
