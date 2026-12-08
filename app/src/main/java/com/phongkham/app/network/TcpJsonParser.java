package com.phongkham.app.network;

import com.phongkham.app.models.Appointment;
import com.phongkham.app.models.AuditLog;
import com.phongkham.app.models.Doctor;
import com.phongkham.app.models.Invoice;
import com.phongkham.app.models.MedicalRecord;
import com.phongkham.app.models.PrescriptionItem;
import com.phongkham.app.models.Specialty;
import com.phongkham.app.models.TimeSlot;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Chuyển đổi gói tin JSON nhận qua TCP Socket thành Model Java trên Android.
 */
public class TcpJsonParser {

    public static List<Specialty> parseSpecialties(JSONArray arr) {
        List<Specialty> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) {
                Specialty s = new Specialty();
                s.setId(o.optInt("id"));
                s.setName(o.optString("name"));
                s.setDescription(o.optString("description"));
                s.setIconName(o.optString("iconName", "ic_general"));
                list.add(s);
            }
        }
        return list;
    }

    public static Doctor parseDoctor(JSONObject o) {
        if (o == null) return null;
        Doctor d = new Doctor();
        d.setId(o.optInt("id"));
        d.setUserId(o.optInt("userId"));
        d.setFullName(o.optString("fullName"));
        d.setSpecialtyId(o.optInt("specialtyId"));
        d.setSpecialtyName(o.optString("specialtyName"));
        d.setDegree(o.optString("degree"));
        d.setExperienceYears(o.optInt("experienceYears"));
        d.setConsultationFee(o.optDouble("consultationFee"));
        d.setRating((float) o.optDouble("rating", 4.9));
        d.setBio(o.optString("bio"));
        d.setWorkingDays(o.optString("workingDays"));
        d.setAvailable(o.optBoolean("isAvailable", true));
        return d;
    }

    public static List<Doctor> parseDoctors(JSONArray arr) {
        List<Doctor> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            Doctor d = parseDoctor(arr.optJSONObject(i));
            if (d != null) list.add(d);
        }
        return list;
    }

    public static List<TimeSlot> parseTimeSlots(JSONArray arr) {
        List<TimeSlot> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) {
                TimeSlot s = new TimeSlot();
                s.setId(o.optInt("id"));
                s.setDoctorId(o.optInt("doctorId"));
                s.setSlotDate(o.optString("slotDate"));
                s.setSlotTime(o.optString("slotTime"));
                s.setMaxPatients(o.optInt("maxPatients", 3));
                s.setBookedPatients(o.optInt("bookedPatients", 0));
                s.setAvailable(o.optBoolean("isAvailable", true));
                list.add(s);
            }
        }
        return list;
    }

    public static Appointment parseAppointment(JSONObject o) {
        if (o == null) return null;
        Appointment a = new Appointment();
        a.setId(o.optInt("id"));
        a.setAppointmentCode(o.optString("appointmentCode"));
        a.setPatientId(o.optInt("patientId"));
        a.setPatientName(o.optString("patientName"));
        a.setPatientPhone(o.optString("patientPhone"));
        a.setDoctorId(o.optInt("doctorId"));
        a.setDoctorName(o.optString("doctorName"));
        a.setSpecialtyName(o.optString("specialtyName"));
        a.setAppointmentDate(o.optString("appointmentDate"));
        a.setTimeSlot(o.optString("timeSlot"));
        a.setRoomCode(o.optString("roomCode", "P101"));
        a.setSymptoms(o.optString("symptoms"));
        a.setAppointmentType(o.optString("appointmentType", "Khám theo hẹn"));
        a.setStatus(o.optString("status", Appointment.STATUS_PENDING));
        a.setQueueNumber(o.optInt("queueNumber", 0));
        a.setFee(o.optDouble("fee", 200000));
        a.setPaid(o.optBoolean("isPaid", false));
        a.setCreatedAt(o.optString("createdAt"));
        return a;
    }

    public static List<Appointment> parseAppointments(JSONArray arr) {
        List<Appointment> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            Appointment a = parseAppointment(arr.optJSONObject(i));
            if (a != null) list.add(a);
        }
        return list;
    }

    public static MedicalRecord parseMedicalRecord(JSONObject o) {
        if (o == null) return null;
        MedicalRecord r = new MedicalRecord();
        r.setId(o.optInt("id"));
        r.setAppointmentId(o.optInt("appointmentId"));
        r.setPatientId(o.optInt("patientId"));
        r.setDoctorId(o.optInt("doctorId"));
        r.setSymptoms(o.optString("symptoms"));
        r.setDifferentialDiagnosis(o.optString("differentialDiagnosis"));
        r.setDiagnosis(o.optString("diagnosis"));
        r.setTestsRequired(o.optString("testsRequired"));
        r.setNotes(o.optString("notes"));
        r.setFollowUpDate(o.optString("followUpDate"));
        r.setCreatedAt(o.optString("createdAt"));
        r.setUpdatedAt(o.optString("updatedAt"));

        List<PrescriptionItem> meds = new ArrayList<>();
        JSONArray medsArr = o.optJSONArray("prescriptionItems");
        if (medsArr != null) {
            for (int i = 0; i < medsArr.length(); i++) {
                JSONObject m = medsArr.optJSONObject(i);
                if (m != null) {
                    meds.add(new PrescriptionItem(
                            m.optString("medicineName"),
                            m.optInt("quantity", 1),
                            m.optString("unit", "viên"),
                            m.optString("dosage"),
                            m.optString("instructions", m.optString("instruction"))
                    ));
                }
            }
        }
        r.setPrescriptionItems(meds);
        return r;
    }

    public static List<MedicalRecord> parseMedicalRecords(JSONArray arr) {
        List<MedicalRecord> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            MedicalRecord r = parseMedicalRecord(arr.optJSONObject(i));
            if (r != null) list.add(r);
        }
        return list;
    }

    public static List<Invoice> parseInvoices(JSONArray arr) {
        List<Invoice> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) {
                Invoice inv = new Invoice();
                inv.setId(o.optInt("id"));
                inv.setAppointmentId(o.optInt("appointmentId"));
                inv.setAppointmentCode(o.optString("appointmentCode"));
                inv.setPatientId(o.optInt("patientId"));
                inv.setPatientName(o.optString("patientName"));
                inv.setConsultationFee(o.optDouble("consultationFee"));
                inv.setMedicineFee(o.optDouble("medicineFee"));
                inv.setTestFee(o.optDouble("testFee"));
                inv.setTotalAmount(o.optDouble("totalAmount"));
                inv.setStatus(o.optString("status", Invoice.STATUS_UNPAID));
                inv.setPaymentMethod(o.optString("paymentMethod"));
                inv.setCreatedAt(o.optString("createdAt"));
                list.add(inv);
            }
        }
        return list;
    }

    public static List<AuditLog> parseAuditLogs(JSONArray arr) {
        List<AuditLog> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) {
                AuditLog log = new AuditLog();
                log.setId(o.optInt("id"));
                log.setUserId(o.optInt("userId"));
                log.setUserName(o.optString("userName"));
                log.setUserRole(o.optString("userRole"));
                log.setAction(o.optString("action"));
                log.setDetails(o.optString("details"));
                log.setTimestamp(o.optString("timestamp"));
                list.add(log);
            }
        }
        return list;
    }
}
