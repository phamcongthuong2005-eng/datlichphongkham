package com.phongkham.server;

import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class ServerDatabase {
    private static final String DATA_DIR = "data";
    private static final String DB_FILE = "data/clinic_server_db.json";
    private static final String EXPORT_DIR = "exports";

    public static final List<JSONObject> users = new ArrayList<>();
    public static final List<JSONObject> specialties = new ArrayList<>();
    public static final List<JSONObject> doctors = new ArrayList<>();
    public static final List<JSONObject> appointments = new ArrayList<>();
    public static final List<JSONObject> medicalRecords = new ArrayList<>();
    public static final List<JSONObject> invoices = new ArrayList<>();
    public static final List<JSONObject> reviews = new ArrayList<>();
    public static final List<JSONObject> doctorLeaves = new ArrayList<>();
    public static final List<JSONObject> slotOverrides = new ArrayList<>();
    public static final List<JSONObject> auditLogs = new ArrayList<>();

    private static final String[] STANDARD_SLOTS = {
            "08:00 - 08:30", "08:30 - 09:00", "09:00 - 09:30", "09:30 - 10:00",
            "10:00 - 10:30", "10:30 - 11:00", "11:00 - 11:30", "11:30 - 12:00",
            "15:00 - 15:30", "15:30 - 16:00", "16:00 - 16:30", "16:30 - 17:00",
            "17:00 - 17:30", "17:30 - 18:00", "18:00 - 18:30", "18:30 - 19:00",
            "19:00 - 19:30", "19:30 - 20:00"
    };

    public static synchronized void init() {
        if (!users.isEmpty()) return;

        try {
            Files.createDirectories(Paths.get(DATA_DIR));
            Files.createDirectories(Paths.get(EXPORT_DIR));
        } catch (IOException ignored) {}

        if (loadFromFile()) {
            ensureDefaultAdminAndOwner();
            return;
        }

        seedDefaultData();
        saveToFile();
    }

    private static void ensureDefaultAdminAndOwner() {
        boolean hasOwner = false;
        boolean hasAdmin = false;
        for (JSONObject u : users) {
            if ("OWNER".equalsIgnoreCase(u.optString("role"))) hasOwner = true;
            if ("ADMIN".equalsIgnoreCase(u.optString("role"))) hasAdmin = true;
        }
        boolean changed = false;
        if (!hasOwner) {
            users.add(createUser(1, "Chủ Phòng Khám Lê Lợi", "chuphongkham@gmail.com", "0900000001", "123456", "OWNER", "Số 12 Lê Lợi, Q.1, TP.HCM", ""));
            changed = true;
        }
        if (!hasAdmin) {
            users.add(createUser(10, "Quản Trị Viên (Admin)", "admin@gmail.com", "0900000010", "123456", "ADMIN", "Số 12 Lê Lợi, Q.1, TP.HCM", ""));
            changed = true;
        }
        if (changed) saveToFile();
    }

    private static void seedDefaultData() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        String now = sdf.format(new Date());

        users.add(createUser(1, "Chủ Phòng Khám Lê Lợi", "chuphongkham@gmail.com", "0900000001", "123456", "OWNER", "Số 12 Lê Lợi, Q.1, TP.HCM", ""));
        users.add(createUser(2, "BS. CKI Phan Ba Hai Bình", "bacsi@gmail.com", "0900000002", "123456", "DOCTOR", "Phòng khám P101", ""));
        users.add(createUser(3, "ThS. BS Trần Thị Mai", "bsmai@gmail.com", "0900000003", "123456", "DOCTOR", "Phòng khám P102", ""));
        users.add(createUser(4, "PGS. TS Lê Hoàng Quân", "bsquan@gmail.com", "0900000004", "123456", "DOCTOR", "Phòng khám P103", ""));
        users.add(createUser(5, "BS. CKII Nguyễn Văn Hùng", "bshung@gmail.com", "0900000008", "123456", "DOCTOR", "Phòng khám P104", ""));
        users.add(createUser(6, "ThS. BS Phạm Thu Trang", "bstrang@gmail.com", "0900000009", "123456", "DOCTOR", "Phòng khám P105", ""));
        users.add(createUser(7, "Lễ Tân Lê Thị Hương", "letan@gmail.com", "0900000005", "123456", "STAFF", "Quầy Tiếp Đón 01", ""));
        users.add(createUser(8, "Lễ Tân Trần Minh Quân", "letan2@gmail.com", "0900000007", "123456", "STAFF", "Quầy Tiếp Đón 02", ""));
        users.add(createUser(9, "Nguyễn Hữu Hậu", "benhnhan@gmail.com", "0912345678", "123456", "PATIENT", "Số 12 Lê Lợi, Phường Bến Nghé, Quận 1, TP. HCM", "Nguyễn Văn An - 0987654321"));
        users.add(createUser(10, "Quản Trị Viên (Admin)", "admin@gmail.com", "0900000010", "123456", "ADMIN", "Phòng Điều Hành", ""));
        users.add(createUser(11, "Y Tá Hoàng Kim Ngân", "yta@gmail.com", "0900000006", "123456", "NURSE", "Phòng Đo Sinh Hiệu P100", ""));

        specialties.add(createSpecialty(1, "Khám Tổng Quát Cơ Xương Khớp", "Khám tầm soát hệ vận động, đau nhức xương khớp và cột sống"));
        specialties.add(createSpecialty(2, "Khám & Trị Liệu Cột Sống - Thoát Vị Đĩa Đệm", "Chuyên sâu thoát vị đĩa đệm thắt lưng L4-L5, thoái hóa cột sống"));
        specialties.add(createSpecialty(3, "Khám & Điều Trị Đau Cổ Vai Gáy", "Điều trị đau cổ vai gáy cấp và mãn tính, hội chứng chèn ép rễ"));
        specialties.add(createSpecialty(4, "Khám & Điều Trị Thoái Hóa Khớp", "Điều trị thoái hóa khớp háng, khớp cổ chân, viêm bao gân"));
        specialties.add(createSpecialty(5, "Bệnh Lý Khớp Gối & Tiêm Acid Hyaluronic / Huyết Tương", "Điều trị tràn dịch gối, tiêm chất nhờn sinh học bôi trơn khớp và PRP"));
        specialties.add(createSpecialty(6, "Đo Mật Độ Xương & Điều Trị Loãng Xương", "Tầm soát loãng xương DEXA, phác đồ bổ sung khoáng chất và phòng gãy xương"));
        specialties.add(createSpecialty(7, "Tái Khám Cơ Xương Khớp & Vật Lý Trị Liệu", "Tái khám theo dõi phác đồ, vật lý trị liệu phục hồi chức năng"));

        doctors.add(createDoctor(1, 2, "BS. CKI Phan Ba Hai Bình", 1, "Khám Tổng Quát Cơ Xương Khớp", "Chuyên Khoa I", 12, 200000, 4.9, "12 năm kinh nghiệm BV Chợ Rẫy, tận tâm và chu đáo", "Thứ 2 - Thứ 7 (08:00 - 20:00)"));
        doctors.add(createDoctor(2, 3, "ThS. BS Trần Thị Mai", 2, "Khám & Trị Liệu Cột Sống - Thoát Vị Đĩa Đệm", "Thạc Sĩ", 9, 350000, 4.9, "Chuyên gia điều trị bảo tồn thoát vị đĩa đệm và cột sống", "Thứ 2 - Thứ 6 (08:00 - 20:00)"));
        doctors.add(createDoctor(3, 4, "PGS. TS Lê Hoàng Quân", 5, "Bệnh Lý Khớp Gối & Tiêm Acid Hyaluronic / Huyết Tương", "PGS. Tiến Sĩ", 20, 400000, 5.0, "Chuyên gia đầu ngành cơ xương khớp & khớp gối kỹ thuật cao", "Thứ 3, 5, 7 (08:00 - 20:00)"));
        doctors.add(createDoctor(4, 5, "BS. CKII Nguyễn Văn Hùng", 3, "Khám & Điều Trị Đau Cổ Vai Gáy", "Chuyên Khoa II", 15, 250000, 4.8, "Chuyên gia giảm đau cơ xương khớp và đau mỏi cổ vai gáy", "Thứ 2, 4, 6, CN (08:00 - 20:00)"));
        doctors.add(createDoctor(5, 6, "ThS. BS Phạm Thu Trang", 6, "Đo Mật Độ Xương & Điều Trị Loãng Xương", "Thạc Sĩ", 8, 300000, 4.9, "Chuyên gia chẩn đoán loãng xương và phục hồi chức năng vận động", "Thứ 2 - Thứ 7 (08:00 - 20:00)"));

        SimpleDateFormat dateFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String today = dateFmt.format(new Date());

        JSONObject appt = new JSONObject();
        appt.put("id", 1);
        appt.put("appointmentCode", "PK-2026-8891");
        appt.put("patientId", 9);
        appt.put("patientName", "Nguyễn Hữu Hậu");
        appt.put("patientPhone", "0912345678");
        appt.put("doctorId", 1);
        appt.put("doctorName", "BS. CKI Phan Ba Hai Bình");
        appt.put("specialtyName", "Khám & Trị Liệu Cột Sống - Thoát Vị Đĩa Đệm");
        appt.put("appointmentDate", today);
        appt.put("timeSlot", "08:30 - 09:00");
        appt.put("symptoms", "Đau thắt lưng âm ỉ lan xuống chân trái, tê bì bắp chân khi ngồi lâu");
        appt.put("appointmentType", "Khám lần đầu");
        appt.put("status", "CONFIRMED");
        appt.put("queueNumber", 1);
        appt.put("fee", 350000);
        appt.put("isPaid", true);
        appt.put("createdAt", now);
        appointments.add(appt);

        JSONObject inv = new JSONObject();
        inv.put("id", 1);
        inv.put("appointmentId", 1);
        inv.put("appointmentCode", "PK-2026-8891");
        inv.put("patientId", 9);
        inv.put("patientName", "Nguyễn Hữu Hậu");
        inv.put("consultationFee", 350000);
        inv.put("medicineFee", 250000);
        inv.put("testFee", 150000);
        inv.put("totalAmount", 750000);
        inv.put("status", "PAID");
        inv.put("paymentMethod", "Chuyển khoản QR Code ngân hàng");
        inv.put("createdAt", now);
        invoices.add(inv);

        logAuditInternal(1, "Hệ Thống", "SYSTEM", "KHỞI TẠO", "Server TCP/IP & Database phòng khám đã khởi động");
    }

    private static boolean loadFromFile() {
        Path p = Paths.get(DB_FILE);
        if (!Files.exists(p)) return false;
        try {
            String raw = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
            if (raw.trim().isEmpty()) return false;
            JSONObject root = new JSONObject(raw);
            readArrayInto(root.optJSONArray("users"), users);
            readArrayInto(root.optJSONArray("specialties"), specialties);
            readArrayInto(root.optJSONArray("doctors"), doctors);
            readArrayInto(root.optJSONArray("appointments"), appointments);
            readArrayInto(root.optJSONArray("medicalRecords"), medicalRecords);
            readArrayInto(root.optJSONArray("invoices"), invoices);
            readArrayInto(root.optJSONArray("reviews"), reviews);
            readArrayInto(root.optJSONArray("doctorLeaves"), doctorLeaves);
            readArrayInto(root.optJSONArray("slotOverrides"), slotOverrides);
            readArrayInto(root.optJSONArray("auditLogs"), auditLogs);
            return !users.isEmpty();
        } catch (Exception e) {
            System.err.println("[DB LOAD WARNING] " + e.getMessage());
            return false;
        }
    }

    private static void readArrayInto(JSONArray arr, List<JSONObject> target) {
        if (arr == null) return;
        target.clear();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) target.add(o);
        }
    }

    private static synchronized void saveToFile() {
        try {
            JSONObject root = new JSONObject();
            root.put("users", new JSONArray(users));
            root.put("specialties", new JSONArray(specialties));
            root.put("doctors", new JSONArray(doctors));
            root.put("appointments", new JSONArray(appointments));
            root.put("medicalRecords", new JSONArray(medicalRecords));
            root.put("invoices", new JSONArray(invoices));
            root.put("reviews", new JSONArray(reviews));
            root.put("doctorLeaves", new JSONArray(doctorLeaves));
            root.put("slotOverrides", new JSONArray(slotOverrides));
            root.put("auditLogs", new JSONArray(auditLogs));
            Files.write(Paths.get(DB_FILE), root.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            System.err.println("[DB SAVE ERROR] " + e.getMessage());
        }
    }

    public static synchronized JSONObject ping(String serverIps, int port) {
        JSONObject res = new JSONObject();
        res.put("status", "SUCCESS");
        res.put("message", "Kết nối TCP Socket thành công!");
        res.put("serverIp", serverIps);
        res.put("port", port);
        res.put("usersCount", users.size());
        res.put("appointmentsCount", appointments.size());
        return res;
    }

    public static synchronized JSONObject login(String account, String password) {
        JSONObject res = new JSONObject();
        for (JSONObject u : users) {
            if ((u.optString("email").equalsIgnoreCase(account) || u.optString("phone").equals(account))
                    && u.optString("password").equals(password)) {
                if (u.optBoolean("isLocked", false)) {
                    res.put("status", "ERROR");
                    res.put("message", "Tài khoản của bạn đã bị khóa bởi Quản trị viên!");
                    return res;
                }
                res.put("status", "SUCCESS");
                res.put("token", "TOKEN_" + UUID.randomUUID().toString());
                res.put("user", u);
                logAudit(u.optInt("id"), u.optString("fullName"), u.optString("role"), "ĐĂNG NHẬP", "Đăng nhập qua TCP Socket thành công");
                return res;
            }
        }
        res.put("status", "ERROR");
        res.put("message", "Tài khoản hoặc mật khẩu không chính xác!");
        return res;
    }

    public static synchronized JSONObject register(JSONObject data) {
        JSONObject res = new JSONObject();
        String phone = data.optString("phone").trim();
        String email = data.optString("email").trim();
        String fullName = data.optString("fullName").trim();
        String password = data.optString("password").trim();

        if (fullName.isEmpty() || phone.isEmpty() || password.isEmpty()) {
            res.put("status", "ERROR");
            res.put("message", "Vui lòng nhập đầy đủ họ tên, SĐT và mật khẩu!");
            return res;
        }

        for (JSONObject u : users) {
            if (!phone.isEmpty() && u.optString("phone").equals(phone)) {
                res.put("status", "ERROR");
                res.put("message", "Số điện thoại đã được đăng ký trong hệ thống!");
                return res;
            }
            if (email.length() > 3 && u.optString("email").equalsIgnoreCase(email)) {
                res.put("status", "ERROR");
                res.put("message", "Email đã được đăng ký trong hệ thống!");
                return res;
            }
        }

        int newId = getNextId(users);
        if (email.isEmpty()) email = phone + "@gmail.com";
        JSONObject newUser = createUser(newId, fullName, email, phone, password, "PATIENT",
                data.optString("address"), data.optString("emergencyContactPhone"));
        users.add(newUser);
        saveToFile();

        res.put("status", "SUCCESS");
        res.put("token", "TOKEN_" + UUID.randomUUID().toString());
        res.put("user", newUser);
        logAudit(newId, fullName, "PATIENT", "ĐĂNG KÝ", "Đăng ký tài khoản bệnh nhân qua TCP Socket");
        return res;
    }

    public static synchronized JSONObject getSpecialties() {
        JSONObject res = new JSONObject();
        res.put("status", "SUCCESS");
        res.put("data", new JSONArray(specialties));
        return res;
    }

    public static synchronized JSONObject getDoctors(String keyword, int specialtyId) {
        JSONObject res = new JSONObject();
        JSONArray arr = new JSONArray();
        String kw = keyword == null ? "" : keyword.toLowerCase().trim();

        for (JSONObject d : doctors) {
            boolean matchSpec = (specialtyId <= 0 || d.optInt("specialtyId") == specialtyId);
            boolean matchKw = kw.isEmpty()
                    || d.optString("fullName").toLowerCase().contains(kw)
                    || d.optString("specialtyName").toLowerCase().contains(kw);
            if (matchSpec && matchKw) {
                arr.put(d);
            }
        }
        res.put("status", "SUCCESS");
        res.put("data", arr);
        return res;
    }

    public static synchronized JSONObject getDoctorByUser(int userId) {
        JSONObject res = new JSONObject();
        for (JSONObject d : doctors) {
            if (d.optInt("userId") == userId) {
                res.put("status", "SUCCESS");
                res.put("data", d);
                return res;
            }
        }
        if (!doctors.isEmpty()) {
            res.put("status", "SUCCESS");
            res.put("data", doctors.get(0));
            return res;
        }
        res.put("status", "ERROR");
        res.put("message", "Không tìm thấy hồ sơ bác sĩ");
        return res;
    }

    public static synchronized JSONObject updateDoctor(JSONObject data) {
        JSONObject res = new JSONObject();
        int docId = data.optInt("id");
        for (JSONObject d : doctors) {
            if (d.optInt("id") == docId) {
                if (data.has("fullName") && !data.optString("fullName").isEmpty()) d.put("fullName", data.optString("fullName"));
                if (data.has("degree")) d.put("degree", data.optString("degree"));
                if (data.has("experienceYears")) d.put("experienceYears", data.optInt("experienceYears"));
                if (data.has("consultationFee")) d.put("consultationFee", data.optDouble("consultationFee"));
                if (data.has("bio")) d.put("bio", data.optString("bio"));
                if (data.has("workingDays")) d.put("workingDays", data.optString("workingDays"));
                saveToFile();
                logAudit(d.optInt("userId"), d.optString("fullName"), "DOCTOR", "CẬP NHẬT HỒ SƠ", "Cập nhật thông tin / lịch làm việc bác sĩ qua TCP");
                res.put("status", "SUCCESS");
                res.put("data", d);
                return res;
            }
        }
        res.put("status", "ERROR");
        res.put("message", "Không tìm thấy bác sĩ ID: " + docId);
        return res;
    }

    public static synchronized boolean isDoctorOnLeaveInternal(int doctorId, String date) {
        for (JSONObject l : doctorLeaves) {
            if (l.optInt("doctorId") == doctorId && l.optString("leaveDate").equals(date)) {
                return true;
            }
        }
        return false;
    }

    public static synchronized JSONObject registerDoctorLeave(int doctorId, String date, String reason) {
        JSONObject res = new JSONObject();
        if (!isDoctorOnLeaveInternal(doctorId, date)) {
            JSONObject leave = new JSONObject();
            leave.put("id", getNextId(doctorLeaves));
            leave.put("doctorId", doctorId);
            leave.put("leaveDate", date);
            leave.put("reason", (reason == null || reason.isEmpty()) ? "Việc cá nhân" : reason);
            leave.put("createdAt", nowStr());
            doctorLeaves.add(leave);
        }
        setDaySlotsInternal(doctorId, date, false);
        saveToFile();
        logAudit(doctorId, "Bác sĩ #" + doctorId, "DOCTOR", "ĐĂNG KÝ NGHỈ PHÉP", "Nghỉ phép ngày " + date + " - " + reason);
        res.put("status", "SUCCESS");
        res.put("message", "Đã lưu đăng ký nghỉ phép ngày " + date + " trên Server");
        return res;
    }

    private static JSONObject findSlotOverride(int doctorId, String date, String slotTime) {
        for (JSONObject s : slotOverrides) {
            if (s.optInt("doctorId") == doctorId && s.optString("slotDate").equals(date) && s.optString("slotTime").equals(slotTime)) {
                return s;
            }
        }
        return null;
    }

    private static void setDaySlotsInternal(int doctorId, String date, boolean isAvailable) {
        for (String slotTime : STANDARD_SLOTS) {
            JSONObject ov = findSlotOverride(doctorId, date, slotTime);
            if (ov == null) {
                ov = new JSONObject();
                ov.put("doctorId", doctorId);
                ov.put("slotDate", date);
                ov.put("slotTime", slotTime);
                ov.put("maxPatients", 3);
                slotOverrides.add(ov);
            }
            ov.put("isAvailable", isAvailable);
        }
        for (JSONObject ov : slotOverrides) {
            if (ov.optInt("doctorId") == doctorId && ov.optString("slotDate").equals(date)) {
                ov.put("isAvailable", isAvailable);
            }
        }
        if (isAvailable) {
            doctorLeaves.removeIf(l -> l.optInt("doctorId") == doctorId && l.optString("leaveDate").equals(date));
        }
    }

    public static synchronized JSONObject toggleSlot(int doctorId, String date, String slotTime, boolean isAvailable) {
        JSONObject ov = findSlotOverride(doctorId, date, slotTime);
        if (ov == null) {
            ov = new JSONObject();
            ov.put("doctorId", doctorId);
            ov.put("slotDate", date);
            ov.put("slotTime", slotTime);
            ov.put("maxPatients", 3);
            slotOverrides.add(ov);
        }
        ov.put("isAvailable", isAvailable);
        saveToFile();
        JSONObject res = new JSONObject();
        res.put("status", "SUCCESS");
        return res;
    }

    public static synchronized JSONObject setDaySlots(int doctorId, String date, boolean isAvailable) {
        setDaySlotsInternal(doctorId, date, isAvailable);
        saveToFile();
        logAudit(doctorId, "Bác sĩ #" + doctorId, "DOCTOR",
                isAvailable ? "MỞ CA KHÁM NGÀY" : "ĐÓNG CA KHÁM NGÀY",
                (isAvailable ? "Mở lại" : "Tạm đóng") + " toàn bộ khung giờ ngày " + date);
        JSONObject res = new JSONObject();
        res.put("status", "SUCCESS");
        return res;
    }

    public static synchronized JSONObject addCustomSlot(int doctorId, String date, String slotTime) {
        JSONObject ov = findSlotOverride(doctorId, date, slotTime);
        if (ov == null) {
            ov = new JSONObject();
            ov.put("doctorId", doctorId);
            ov.put("slotDate", date);
            ov.put("slotTime", slotTime);
            ov.put("maxPatients", 3);
            slotOverrides.add(ov);
        }
        ov.put("isAvailable", true);
        ov.put("isCustom", true);
        saveToFile();
        JSONObject res = new JSONObject();
        res.put("status", "SUCCESS");
        return res;
    }

    public static synchronized JSONObject getAvailableSlots(int doctorId, String date, boolean includeClosed) {
        JSONObject res = new JSONObject();
        boolean onLeave = isDoctorOnLeaveInternal(doctorId, date);
        res.put("isOnLeave", onLeave);

        if (onLeave && !includeClosed) {
            res.put("status", "SUCCESS");
            res.put("data", new JSONArray());
            res.put("message", "Bác sĩ đã đăng ký nghỉ phép ngày " + date);
            return res;
        }

        List<String> slotTimes = new ArrayList<>(Arrays.asList(STANDARD_SLOTS));
        for (JSONObject ov : slotOverrides) {
            if (ov.optInt("doctorId") == doctorId && ov.optString("slotDate").equals(date)) {
                String st = ov.optString("slotTime");
                if (!slotTimes.contains(st)) slotTimes.add(st);
            }
        }
        Collections.sort(slotTimes);

        JSONArray arr = new JSONArray();
        for (int i = 0; i < slotTimes.size(); i++) {
            String slotTime = slotTimes.get(i);
            int bookedCount = 0;
            for (JSONObject a : appointments) {
                if (a.optInt("doctorId") == doctorId && a.optString("appointmentDate").equals(date)
                        && a.optString("timeSlot").equals(slotTime) && !a.optString("status").equals("CANCELLED")) {
                    bookedCount++;
                }
            }

            JSONObject ov = findSlotOverride(doctorId, date, slotTime);
            boolean manuallyOpen = ov == null || ov.optBoolean("isAvailable", true);
            boolean avail = !onLeave && manuallyOpen && (bookedCount < 3);

            if (!includeClosed && !avail) continue;

            JSONObject slot = new JSONObject();
            slot.put("id", i + 1);
            slot.put("doctorId", doctorId);
            slot.put("slotDate", date);
            slot.put("slotTime", slotTime);
            slot.put("maxPatients", 3);
            slot.put("bookedPatients", bookedCount);
            slot.put("isAvailable", avail);
            arr.put(slot);
        }

        res.put("status", "SUCCESS");
        res.put("data", arr);
        return res;
    }

    public static synchronized JSONObject bookAppointment(JSONObject data) {
        JSONObject res = new JSONObject();
        int patientId = data.optInt("patientId");
        int doctorId = data.optInt("doctorId");
        String date = data.optString("appointmentDate");
        String slotTime = data.optString("timeSlot");
        String patientName = data.optString("patientName");
        String patientPhone = data.optString("patientPhone");

        // Nếu đặt lịch hộ khách vãng lai (chưa có patientId) -> tìm hoặc tạo user
        if (patientId <= 0 && !patientPhone.isEmpty()) {
            for (JSONObject u : users) {
                if (u.optString("phone").equals(patientPhone)) {
                    patientId = u.optInt("id");
                    if (patientName.isEmpty()) patientName = u.optString("fullName");
                    break;
                }
            }
            if (patientId <= 0) {
                patientId = getNextId(users);
                JSONObject newPatient = createUser(patientId, patientName, patientPhone + "@phongkham.vn",
                        patientPhone, "123456", "PATIENT", "", "");
                users.add(newPatient);
            }
        }

        if (isDoctorOnLeaveInternal(doctorId, date)) {
            res.put("status", "ERROR");
            res.put("message", "Bác sĩ đã đăng ký nghỉ phép ngày " + date + "! Không thể đặt lịch.");
            return res;
        }

        JSONObject ov = findSlotOverride(doctorId, date, slotTime);
        if (ov != null && !ov.optBoolean("isAvailable", true)) {
            res.put("status", "ERROR");
            res.put("message", "Khung giờ " + slotTime + " đã được bác sĩ tạm đóng!");
            return res;
        }

        for (JSONObject a : appointments) {
            if (a.optInt("patientId") == patientId && a.optString("appointmentDate").equals(date)
                    && a.optString("timeSlot").equals(slotTime) && !a.optString("status").equals("CANCELLED")) {
                res.put("status", "ERROR");
                res.put("message", "Bạn đã có lịch khám khác trong khung giờ này!");
                return res;
            }
        }

        int booked = 0;
        for (JSONObject a : appointments) {
            if (a.optInt("doctorId") == doctorId && a.optString("appointmentDate").equals(date)
                    && a.optString("timeSlot").equals(slotTime) && !a.optString("status").equals("CANCELLED")) {
                booked++;
            }
        }
        if (booked >= 3) {
            res.put("status", "ERROR");
            res.put("message", "Khung giờ này vừa mới đầy (3/3), vui lòng chọn giờ khác!");
            return res;
        }

        // Tìm SĐT bệnh nhân nếu chưa truyền
        if (patientPhone.isEmpty()) {
            for (JSONObject u : users) {
                if (u.optInt("id") == patientId) {
                    patientPhone = u.optString("phone");
                    break;
                }
            }
        }

        int newId = getNextId(appointments);
        String code = "PK-2026-" + ((int)(Math.random() * 9000) + 1000);
        String initialStatus = data.optString("status");
        if (initialStatus.isEmpty()) initialStatus = "PENDING";

        int queueNumber = 0;
        if ("CONFIRMED".equals(initialStatus)) {
            queueNumber = getNextQueueNumber(date);
        }

        JSONObject appt = new JSONObject(data.toString());
        appt.put("id", newId);
        appt.put("patientId", patientId);
        appt.put("patientName", patientName);
        appt.put("patientPhone", patientPhone);
        appt.put("appointmentCode", code);
        appt.put("status", initialStatus);
        appt.put("queueNumber", queueNumber);
        appt.put("isPaid", false);
        appt.put("createdAt", nowStr());
        appointments.add(appt);
        saveToFile();

        logAudit(patientId, patientName, "CONFIRMED".equals(initialStatus) ? "STAFF" : "PATIENT",
                "ĐẶT LỊCH TCP", "Đặt lịch thành công mã " + code + " ngày " + date + " lúc " + slotTime);

        res.put("status", "SUCCESS");
        res.put("appointmentCode", code);
        res.put("appointment", appt);
        return res;
    }

    public static synchronized JSONObject getPatientAppointments(int patientId) {
        JSONObject res = new JSONObject();
        JSONArray arr = new JSONArray();
        for (int i = appointments.size() - 1; i >= 0; i--) {
            JSONObject a = appointments.get(i);
            if (a.optInt("patientId") == patientId) {
                arr.put(a);
            }
        }
        res.put("status", "SUCCESS");
        res.put("data", arr);
        return res;
    }

    public static synchronized JSONObject getDoctorAppointments(int doctorId, String date) {
        JSONObject res = new JSONObject();
        JSONArray arr = new JSONArray();
        for (JSONObject a : appointments) {
            if (a.optInt("doctorId") == doctorId && (date == null || date.isEmpty() || a.optString("appointmentDate").equals(date))) {
                arr.put(a);
            }
        }
        res.put("status", "SUCCESS");
        res.put("data", arr);
        return res;
    }

    public static synchronized JSONObject getAllAppointments(String date) {
        JSONObject res = new JSONObject();
        JSONArray arr = new JSONArray();
        for (JSONObject a : appointments) {
            if (date == null || date.isEmpty() || a.optString("appointmentDate").equals(date)) {
                arr.put(a);
            }
        }
        res.put("status", "SUCCESS");
        res.put("data", arr);
        return res;
    }

    public static synchronized JSONObject updateStatus(int appointmentId, String newStatus, String reason) {
        JSONObject res = new JSONObject();
        for (JSONObject a : appointments) {
            if (a.optInt("id") == appointmentId) {
                a.put("status", newStatus);
                if (reason != null && !reason.isEmpty()) a.put("cancelReason", reason);
                saveToFile();
                logAudit(a.optInt("patientId"), a.optString("patientName"), "SYSTEM",
                        "CẬP NHẬT LỊCH HẸN", "Mã " + a.optString("appointmentCode") + " -> " + newStatus);
                res.put("status", "SUCCESS");
                return res;
            }
        }
        res.put("status", "ERROR");
        res.put("message", "Không tìm thấy lịch hẹn ID: " + appointmentId);
        return res;
    }

    private static int getNextQueueNumber(String date) {
        int maxQ = 0;
        for (JSONObject a : appointments) {
            if (a.optString("appointmentDate").equals(date)) {
                maxQ = Math.max(maxQ, a.optInt("queueNumber", 0));
            }
        }
        return maxQ + 1;
    }

    public static synchronized JSONObject checkInPatient(int appointmentId, String date) {
        JSONObject res = new JSONObject();
        for (JSONObject a : appointments) {
            if (a.optInt("id") == appointmentId) {
                String apptDate = (date == null || date.isEmpty()) ? a.optString("appointmentDate") : date;
                int nextQ = a.optInt("queueNumber", 0) > 0 ? a.optInt("queueNumber") : getNextQueueNumber(apptDate);
                a.put("queueNumber", nextQ);
                a.put("status", "CONFIRMED");
                saveToFile();
                logAudit(0, "Lễ Tân", "STAFF", "CHECK-IN BỆNH NHÂN",
                        "Check-in " + a.optString("patientName") + " (" + a.optString("appointmentCode") + ") - STT #" + nextQ);
                res.put("status", "SUCCESS");
                res.put("queueNumber", nextQ);
                return res;
            }
        }
        res.put("status", "ERROR");
        res.put("message", "Không tìm thấy lịch hẹn");
        return res;
    }

    public static synchronized JSONObject saveMedicalRecord(JSONObject data) {
        JSONObject res = new JSONObject();
        int apptId = data.optInt("appointmentId");
        medicalRecords.removeIf(r -> r.optInt("appointmentId") == apptId);

        JSONObject rec = new JSONObject(data.toString());
        if (rec.optInt("id") <= 0) rec.put("id", getNextId(medicalRecords));
        if (rec.optString("createdAt").isEmpty()) rec.put("createdAt", nowStr());
        rec.put("updatedAt", nowStr());
        medicalRecords.add(rec);

        updateStatus(apptId, "COMPLETED", "");
        saveToFile();
        logAudit(rec.optInt("doctorId"), "Bác sĩ", "DOCTOR", "KẾT QUẢ KHÁM BỆNH",
                "Lưu bệnh án cho lịch hẹn ID #" + apptId + " - Chẩn đoán: " + rec.optString("diagnosis"));

        res.put("status", "SUCCESS");
        res.put("data", rec);
        return res;
    }

    public static synchronized JSONObject getMedicalRecord(int appointmentId) {
        JSONObject res = new JSONObject();
        for (JSONObject r : medicalRecords) {
            if (r.optInt("appointmentId") == appointmentId) {
                res.put("status", "SUCCESS");
                res.put("data", r);
                return res;
            }
        }
        res.put("status", "ERROR");
        res.put("message", "Chưa có hồ sơ khám cho lịch hẹn này");
        return res;
    }

    public static synchronized JSONObject getPatientMedicalRecords(int patientId) {
        JSONObject res = new JSONObject();
        JSONArray arr = new JSONArray();
        for (int i = medicalRecords.size() - 1; i >= 0; i--) {
            JSONObject r = medicalRecords.get(i);
            if (r.optInt("patientId") == patientId) {
                arr.put(r);
            }
        }
        res.put("status", "SUCCESS");
        res.put("data", arr);
        return res;
    }

    public static synchronized JSONObject createInvoice(JSONObject data) {
        JSONObject res = new JSONObject();
        int apptId = data.optInt("appointmentId");
        invoices.removeIf(inv -> inv.optInt("appointmentId") == apptId && apptId > 0);

        JSONObject inv = new JSONObject(data.toString());
        inv.put("id", getNextId(invoices));
        if (inv.optString("createdAt").isEmpty()) inv.put("createdAt", nowStr());
        invoices.add(inv);

        for (JSONObject a : appointments) {
            if (a.optInt("id") == apptId) {
                a.put("isPaid", "PAID".equals(inv.optString("status")));
                break;
            }
        }
        saveToFile();
        logAudit(0, "Lễ Tân", "STAFF", "THU PHÍ KHÁM",
                "Lập hóa đơn " + inv.optString("appointmentCode") + " - Tổng: " + inv.optDouble("totalAmount"));

        res.put("status", "SUCCESS");
        res.put("data", inv);
        return res;
    }

    public static synchronized JSONObject getAllInvoices() {
        JSONObject res = new JSONObject();
        res.put("status", "SUCCESS");
        res.put("data", new JSONArray(invoices));
        return res;
    }

    public static synchronized JSONObject updateInvoiceStatus(int invoiceId, String status, String method) {
        JSONObject res = new JSONObject();
        for (JSONObject inv : invoices) {
            if (inv.optInt("id") == invoiceId) {
                inv.put("status", status);
                if (method != null && !method.isEmpty()) inv.put("paymentMethod", method);
                saveToFile();
                res.put("status", "SUCCESS");
                return res;
            }
        }
        res.put("status", "ERROR");
        res.put("message", "Không tìm thấy hóa đơn");
        return res;
    }

    public static synchronized JSONObject getOwnerStats() {
        JSONObject res = new JSONObject();
        double totalRevenue = 0;
        double consultRev = 0;
        double medicineRev = 0;
        double testRev = 0;

        for (JSONObject inv : invoices) {
            if ("PAID".equals(inv.optString("status"))) {
                totalRevenue += inv.optDouble("totalAmount");
                consultRev += inv.optDouble("consultationFee");
                medicineRev += inv.optDouble("medicineFee");
                testRev += inv.optDouble("testFee");
            }
        }

        int completed = 0, cancelled = 0, pending = 0, confirmed = 0;
        for (JSONObject a : appointments) {
            String st = a.optString("status");
            if ("COMPLETED".equals(st)) completed++;
            else if ("CANCELLED".equals(st)) cancelled++;
            else if ("CONFIRMED".equals(st)) confirmed++;
            else pending++;
        }

        res.put("status", "SUCCESS");
        res.put("totalRevenue", totalRevenue);
        res.put("consultationRevenue", consultRev);
        res.put("medicineRevenue", medicineRev);
        res.put("procedureRevenue", testRev);
        res.put("completedCount", completed);
        res.put("cancelledCount", cancelled);
        res.put("confirmedCount", confirmed);
        res.put("pendingCount", pending);
        return res;
    }

    public static synchronized JSONObject getStaffSchedules(String date) {
        JSONObject res = new JSONObject();
        JSONArray items = new JSONArray();
        int roomIdx = 101;
        for (JSONObject d : doctors) {
            JSONObject item = new JSONObject();
            item.put("role", "BÁC SĨ");
            item.put("name", d.optString("fullName"));
            item.put("phone", "090000000" + d.optInt("id"));
            item.put("room", "Phòng " + (roomIdx++) + " - " + d.optString("specialtyName"));
            item.put("shiftTime", "Ca Trực: 08:00 - 12:00 & 15:00 - 20:00");
            boolean onLeave = isDoctorOnLeaveInternal(d.optInt("id"), date);
            item.put("isOnLeave", onLeave);
            item.put("note", onLeave ? "Đã đăng ký nghỉ phép ngày " + date : "Đang phục vụ khám chuyên khoa Cơ Xương Khớp");
            items.put(item);
        }
        for (JSONObject u : users) {
            String r = u.optString("role");
            if ("STAFF".equals(r) || "NURSE".equals(r)) {
                JSONObject item = new JSONObject();
                item.put("role", "STAFF".equals(r) ? "LỄ TÂN" : "ĐIỀU DƯỠNG");
                item.put("name", u.optString("fullName"));
                item.put("phone", u.optString("phone"));
                item.put("room", "STAFF".equals(r) ? "Quầy Tiếp Nhận & Điều Phối" : "Phòng Đo Sinh Hiệu P100");
                item.put("shiftTime", "Ca Hành Chính (07:30 - 17:30)");
                item.put("isOnLeave", false);
                item.put("note", "STAFF".equals(r) ? "Tiếp đón, điểm danh & thu viện phí" : "Đo sinh hiệu bệnh nhân trước khi vào khám");
                items.put(item);
            }
        }
        res.put("status", "SUCCESS");
        res.put("data", items);
        return res;
    }

    public static synchronized JSONObject addReview(JSONObject data) {
        JSONObject res = new JSONObject();
        reviews.add(data);
        saveToFile();
        res.put("status", "SUCCESS");
        return res;
    }

    public static synchronized JSONObject getAuditLogs() {
        JSONObject res = new JSONObject();
        res.put("status", "SUCCESS");
        res.put("data", new JSONArray(auditLogs));
        return res;
    }

    public static synchronized JSONObject getUsers() {
        JSONObject res = new JSONObject();
        res.put("status", "SUCCESS");
        res.put("data", new JSONArray(users));
        return res;
    }

    // ==================== FILE TRANSFER GENERATORS ====================

    public static synchronized File generateMedicalRecordFile(int appointmentId) throws IOException {
        Files.createDirectories(Paths.get(EXPORT_DIR));
        JSONObject appt = null;
        for (JSONObject a : appointments) {
            if (a.optInt("id") == appointmentId) {
                appt = a;
                break;
            }
        }
        JSONObject rec = null;
        for (JSONObject r : medicalRecords) {
            if (r.optInt("appointmentId") == appointmentId) {
                rec = r;
                break;
            }
        }

        String code = appt != null ? appt.optString("appointmentCode") : ("APPT_" + appointmentId);
        String fileName = "PhieuKham_" + code.replaceAll("[^a-zA-Z0-9_-]", "_") + ".txt";
        File file = new File(EXPORT_DIR, fileName);

        StringBuilder sb = new StringBuilder();
        sb.append("==============================================================\n");
        sb.append("        PHÒNG KHÁM LÊ LỢI - CHUYÊN KHOA CƠ XƯƠNG KHỚP         \n");
        sb.append("        PHIẾU KẾT QUẢ KHÁM BỆNH & ĐƠN THUỐC ĐIỀU TRỊ          \n");
        sb.append("==============================================================\n\n");
        if (appt != null) {
            sb.append("Mã lịch hẹn : ").append(appt.optString("appointmentCode")).append("\n");
            sb.append("Bệnh nhân   : ").append(appt.optString("patientName")).append(" (SĐT: ").append(appt.optString("patientPhone")).append(")\n");
            sb.append("Bác sĩ khám : ").append(appt.optString("doctorName")).append("\n");
            sb.append("Chuyên khoa : ").append(appt.optString("specialtyName")).append("\n");
            sb.append("Ngày khám   : ").append(appt.optString("appointmentDate")).append(" | ").append(appt.optString("timeSlot")).append("\n\n");
        } else {
            sb.append("Mã hồ sơ    : #").append(appointmentId).append("\n\n");
        }

        sb.append("--- KẾT QUẢ LÂM SÀNG ---\n");
        if (rec != null) {
            sb.append("• Triệu chứng        : ").append(rec.optString("symptoms")).append("\n");
            sb.append("• Chẩn đoán xác định : ").append(rec.optString("diagnosis")).append("\n");
            sb.append("• Chẩn đoán phân biệt: ").append(rec.optString("differentialDiagnosis")).append("\n");
            sb.append("• Chỉ định xét nghiệm: ").append(rec.optString("testsRequired")).append("\n");
            sb.append("• Lời dặn bác sĩ     : ").append(rec.optString("notes")).append("\n");
            sb.append("• Hẹn tái khám       : ").append(rec.optString("followUpDate")).append("\n\n");

            sb.append("--- ĐƠN THUỐC KÊ TẠI QUẦY ---\n");
            JSONArray meds = rec.optJSONArray("prescriptionItems");
            if (meds != null && meds.length() > 0) {
                for (int i = 0; i < meds.length(); i++) {
                    JSONObject m = meds.optJSONObject(i);
                    if (m != null) {
                        sb.append(String.format("%d. %s - SL: %d %s\n   Liều dùng: %s | Lưu ý: %s\n",
                                (i + 1), m.optString("medicineName"), m.optInt("quantity"),
                                m.optString("unit"), m.optString("dosage"),
                                m.optString("instructions", m.optString("instruction"))));
                    }
                }
            } else {
                sb.append("(Chưa kê đơn thuốc kèm theo)\n");
            }
        } else {
            sb.append("• Triệu chứng: ").append(appt != null ? appt.optString("symptoms") : "").append("\n");
            sb.append("• Chẩn đoán  : Đang cập nhật / Chưa có bệnh án điện tử trên Server.\n");
        }

        sb.append("\n--------------------------------------------------------------\n");
        sb.append("Xuất trực tiếp từ TCP Socket Server lúc: ").append(nowStr()).append("\n");

        Files.write(file.toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
        logAudit(0, "Server TCP", "SYSTEM", "XUẤT FILE PHIẾU KHÁM", "Truyền file " + fileName + " qua TCP Socket");
        return file;
    }

    public static synchronized File generateRevenueReportFile() throws IOException {
        Files.createDirectories(Paths.get(EXPORT_DIR));
        String today = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String fileName = "BaoCaoDoanhThu_" + today + ".txt";
        File file = new File(EXPORT_DIR, fileName);

        JSONObject stats = getOwnerStats();
        double total = stats.optDouble("totalRevenue");
        double consult = stats.optDouble("consultationRevenue");
        double med = stats.optDouble("medicineRevenue");
        double proc = stats.optDouble("procedureRevenue");
        double doctorPayout = consult * 0.70;
        double netProfit = total - doctorPayout;

        StringBuilder sb = new StringBuilder();
        sb.append("==============================================================\n");
        sb.append("        BÁO CÁO DOANH THU PHÒNG KHÁM LÊ LỢI (TCP FILE)       \n");
        sb.append("==============================================================\n");
        sb.append("Thời gian xuất : ").append(nowStr()).append("\n");
        sb.append("Tổng lịch hẹn  : ").append(appointments.size()).append(" ca\n");
        sb.append("  - Hoàn tất   : ").append(stats.optInt("completedCount")).append(" ca\n");
        sb.append("  - Đã xác nhận: ").append(stats.optInt("confirmedCount")).append(" ca\n");
        sb.append("  - Chờ duyệt  : ").append(stats.optInt("pendingCount")).append(" ca\n");
        sb.append("  - Đã hủy     : ").append(stats.optInt("cancelledCount")).append(" ca\n\n");
        sb.append("--- CHI TIẾT NGUỒN THU (VNĐ) ---\n");
        sb.append(String.format("• Tiền khám bệnh : %,.0f đ\n", consult));
        sb.append(String.format("• Tiền thuốc     : %,.0f đ\n", med));
        sb.append(String.format("• Tiền xét nghiệm: %,.0f đ\n", proc));
        sb.append("--------------------------------------------------------------\n");
        sb.append(String.format("TỔNG DOANH THU   : %,.0f đ\n", total));
        sb.append(String.format("CHI TRẢ BÁC SĨ   : %,.0f đ (70%% tiền khám)\n", doctorPayout));
        sb.append(String.format("LỢI NHUẬN RÒNG   : %,.0f đ\n", netProfit));
        sb.append("==============================================================\n");

        Files.write(file.toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
        logAudit(1, "Chủ Phòng Khám", "OWNER", "XUẤT FILE BÁO CÁO", "Tải báo cáo doanh thu " + fileName + " qua TCP Socket");
        return file;
    }

    public static synchronized void logAudit(int userId, String userName, String role, String action, String details) {
        logAuditInternal(userId, userName, role, action, details);
        saveToFile();
    }

    private static void logAuditInternal(int userId, String userName, String role, String action, String details) {
        JSONObject log = new JSONObject();
        log.put("id", auditLogs.size() + 1);
        log.put("userId", userId);
        log.put("userName", userName);
        log.put("userRole", role);
        log.put("action", action);
        log.put("details", details);
        log.put("timestamp", nowStr());
        auditLogs.add(0, log);
    }

    private static int getNextId(List<JSONObject> list) {
        int max = 0;
        for (JSONObject o : list) {
            max = Math.max(max, o.optInt("id", 0));
        }
        return max + 1;
    }

    private static String nowStr() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
    }

    private static JSONObject createUser(int id, String name, String email, String phone, String pass, String role, String address, String emergency) {
        JSONObject u = new JSONObject();
        u.put("id", id);
        u.put("fullName", name);
        u.put("email", email);
        u.put("phone", phone);
        u.put("password", pass);
        u.put("role", role);
        u.put("address", address);
        u.put("emergencyContactPhone", emergency);
        u.put("isLocked", false);
        return u;
    }

    private static JSONObject createSpecialty(int id, String name, String desc) {
        JSONObject s = new JSONObject();
        s.put("id", id);
        s.put("name", name);
        s.put("description", desc);
        return s;
    }

    private static JSONObject createDoctor(int id, int userId, String name, int specId, String specName, String deg, int exp, double fee, double rating, String bio, String days) {
        JSONObject d = new JSONObject();
        d.put("id", id);
        d.put("userId", userId);
        d.put("fullName", name);
        d.put("specialtyId", specId);
        d.put("specialtyName", specName);
        d.put("degree", deg);
        d.put("experienceYears", exp);
        d.put("consultationFee", fee);
        d.put("rating", rating);
        d.put("bio", bio);
        d.put("workingDays", days);
        return d;
    }
}
