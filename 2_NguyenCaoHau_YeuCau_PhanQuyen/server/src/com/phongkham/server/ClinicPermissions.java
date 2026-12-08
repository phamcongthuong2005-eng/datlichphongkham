package com.phongkham.server;

import java.util.LinkedHashMap;
import java.util.Map;

final class ClinicPermissions {
    enum Access {
        NONE("0"), VIEW("V"), PARTIAL("P"), FULL("T");

        final String code;

        Access(String code) {
            this.code = code;
        }
    }

    static final String[] ROLES = {"OWNER", "ADMIN", "HR_MANAGER", "OPS_MANAGER", "DOCTOR",
            "NURSE", "STAFF", "PATIENT", "ACCOUNTANT", "FACILITY", "RECEPTIONIST"};
    static final Map<String, Map<String, Access>> RULES = new LinkedHashMap<>();

    static {
        grant(Access.VIEW, ROLES, "GET_SPECIALTIES GET_DOCTORS GET_AVAILABLE_SLOTS GET_CONSULTATION_SERVICES NOTIFICATION_LIST");
        grant(Access.PARTIAL, ROLES, "AUTH_LOGOUT AUTH_CHANGE_PASSWORD NOTIFICATION_MARK_READ");
        grant(Access.VIEW, roles("PATIENT"), "APPOINTMENT_LIST_OWN PATIENT_PROFILE_GET");
        grant(Access.VIEW, roles("PATIENT", "STAFF", "RECEPTIONIST"), "FOLLOW_UP_LIST");
        grant(Access.VIEW, roles("PATIENT", "DOCTOR"), "GET_MEDICAL_RECORD REFERRAL_GET");
        grant(Access.PARTIAL, roles("PATIENT"), "PATIENT_PROFILE_UPDATE");
        grant(Access.PARTIAL, roles("PATIENT", "STAFF", "RECEPTIONIST"),
                "APPOINTMENT_CREATE APPOINTMENT_CANCEL APPOINTMENT_RESCHEDULE");
        grant(Access.VIEW, roles("DOCTOR"), "GET_DOCTOR_APPOINTMENTS CLINICAL_GET_CONTEXT SERVICE_LIST");
        grant(Access.PARTIAL, roles("DOCTOR"),
                "APPOINTMENT_UPDATE_STATUS MEDICAL_RECORD_FINALIZE REFERRAL_CREATE"
                        + " SERVICE_ORDER_CREATE SERVICE_ORDER_COMPLETE SERVICE_ORDER_CANCEL AVAILABILITY_SET");
        grant(Access.VIEW, roles("STAFF", "RECEPTIONIST"), "PATIENT_LOOKUP GET_ALL_APPOINTMENTS HANDOVER_GET");
        grant(Access.PARTIAL, roles("STAFF", "RECEPTIONIST"),
                "APPOINTMENT_CHECK_IN FOLLOW_UP_CONTACT HANDOVER_CREATE HANDOVER_ACCEPT");
        grant(Access.VIEW, roles("NURSE"), "CLINICAL_NURSE_QUEUE CLINICAL_SERVICE_QUEUE");
        grant(Access.PARTIAL, roles("NURSE"), "SERVICE_ORDER_PREPARE SERVICE_ORDER_COMPLETE");
        grant(Access.VIEW, roles("NURSE", "STAFF", "RECEPTIONIST", "HR_MANAGER", "OPS_MANAGER"), "SHIFT_SUPPORT_LIST");
        grant(Access.VIEW, roles("STAFF", "RECEPTIONIST", "HR_MANAGER", "OPS_MANAGER"), "SHIFT_SUPPORT_CANDIDATES");
        grant(Access.PARTIAL, roles("NURSE", "STAFF", "RECEPTIONIST"), "SUPPORT_AVAILABILITY_SET");
        grant(Access.PARTIAL, roles("STAFF", "RECEPTIONIST", "HR_MANAGER"), "SHIFT_SUPPORT_ASSIGN");
        grant(Access.FULL, roles("OPS_MANAGER"), "SHIFT_SUPPORT_REPLACE");
        grant(Access.PARTIAL, roles("NURSE"), "CLINICAL_SAVE_VITALS");
        grant(Access.VIEW, roles("OWNER", "HR_MANAGER", "OPS_MANAGER", "DOCTOR", "STAFF", "RECEPTIONIST"), "SCHEDULE_LIST");
        grant(Access.PARTIAL, roles("STAFF", "RECEPTIONIST", "HR_MANAGER"), "SHIFT_ASSIGN");
        grant(Access.VIEW, roles("OPS_MANAGER"), "SHIFT_REPLACEMENT_CANDIDATES");
        grant(Access.FULL, roles("OPS_MANAGER"), "SHIFT_REPLACE SHIFT_LOCK");
        grant(Access.PARTIAL, roles("DOCTOR"), "MEDICAL_RECORD_AMEND");
        grant(Access.FULL, roles("OWNER"), "CLINIC_SET_CANCELLATION_HOURS");
        grant(Access.VIEW, roles("ACCOUNTANT"), "BILLING_QUEUE INVOICE_GET");
        grant(Access.VIEW, roles("ACCOUNTANT", "OWNER"), "PAYMENT_ADJUSTMENT_LIST");
        grant(Access.PARTIAL, roles("ACCOUNTANT"), "PAYMENT_ADJUSTMENT_REQUEST PAYMENT_ADJUSTMENT_APPLY");
        grant(Access.FULL, roles("OWNER"), "PAYMENT_ADJUSTMENT_REVIEW");
        grant(Access.PARTIAL, roles("ACCOUNTANT"), "INVOICE_CREATE PAYMENT_CREATE PAYROLL_PREPARE");
        grant(Access.VIEW, roles("OWNER", "ADMIN"), "ACCOUNT_LIST SYSTEM_HEALTH");
        grant(Access.PARTIAL, roles("OWNER", "ADMIN"), "ACCOUNT_SET_LOCK");
        grant(Access.FULL, roles("OWNER"), "ACCOUNT_SET_ROLE ACCOUNT_CREATE_EMPLOYEE EMPLOYEE_SET_RATE PROPOSAL_REVIEW");
        grant(Access.VIEW, roles("OWNER"), "GET_AUDIT_LOGS");
        grant(Access.VIEW, roles("OWNER", "OPS_MANAGER"), "REPORT_SUMMARY");
        grant(Access.VIEW, roles("OWNER", "HR_MANAGER", "ACCOUNTANT"), "EMPLOYEE_LIST");
        grant(Access.PARTIAL, roles("HR_MANAGER"), "EMPLOYEE_SAVE");
        grant(Access.VIEW, roles("FACILITY", "NURSE", "OPS_MANAGER", "OWNER"), "ASSET_LIST PROPOSAL_LIST");
        grant(Access.VIEW, roles("OPS_MANAGER", "OWNER"), "CATALOG_LIST ROOM_LIST");
        grant(Access.FULL, roles("OPS_MANAGER", "OWNER"), "CATALOG_SERVICE_SAVE ROOM_SAVE");
        grant(Access.FULL, roles("FACILITY", "OPS_MANAGER"), "ASSET_ADD");
        grant(Access.PARTIAL, roles("FACILITY", "OPS_MANAGER", "NURSE"), "ASSET_SET_STATUS");
        grant(Access.PARTIAL, roles("FACILITY", "NURSE"), "PROPOSAL_CREATE");
        grant(Access.PARTIAL, roles("FACILITY", "OPS_MANAGER"), "ASSET_COUNT");
        grant(Access.VIEW, roles("ACCOUNTANT"), "PROPOSAL_LIST");
        grant(Access.PARTIAL, roles("ACCOUNTANT"), "PROPOSAL_EXPENSE");
        grant(Access.VIEW, roles("ACCOUNTANT", "OPS_MANAGER", "OWNER"), "PAYROLL_LIST");
        grant(Access.PARTIAL, roles("ACCOUNTANT", "OPS_MANAGER", "OWNER"), "PAYROLL_TRANSITION");
    }

    private ClinicPermissions() {}

    static boolean known(String action) {
        return RULES.containsKey(action);
    }

    static Access get(String role, String action) {
        return RULES.getOrDefault(action, Map.of()).getOrDefault(role, Access.NONE);
    }

    private static String[] roles(String... names) {
        return names;
    }

    private static void grant(Access access, String[] roles, String actions) {
        for (String action : actions.split(" ")) {
            Map<String, Access> assigned = RULES.computeIfAbsent(action, ignored -> new LinkedHashMap<>());
            for (String role : roles) assigned.put(role, access);
        }
    }
}
