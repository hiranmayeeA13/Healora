package com.clinic.util;

import com.clinic.model.Appointment;
import com.clinic.model.Doctor;
import com.clinic.model.Patient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lightweight, zero-dependency JSON serialization and flat-object parsing helpers.
 */
public final class JsonUtil {
    private static final Pattern JSON_PAIR_PATTERN = Pattern.compile(
            "\"([^\"]+)\"\\s*:\\s*(?:\"((?:\\\\.|[^\"\\\\])*)\"|(-?\\d+(?:\\.\\d+)?)|true|false|null)"
    );

    private JsonUtil() {
    }

    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    public static String quote(String value) {
        return "\"" + escape(value) + "\"";
    }

    public static Map<String, String> parseFlatObject(String json) {
        Map<String, String> map = new LinkedHashMap<>();
        if (json == null || json.isBlank()) {
            return map;
        }
        Matcher matcher = JSON_PAIR_PATTERN.matcher(json);
        while (matcher.find()) {
            String key = unescape(matcher.group(1));
            String strVal = matcher.group(2);
            String numVal = matcher.group(3);
            if (strVal != null) {
                map.put(key, unescape(strVal));
            } else if (numVal != null) {
                map.put(key, numVal);
            } else {
                String rawMatch = matcher.group(0);
                if (rawMatch.endsWith("true")) {
                    map.put(key, "true");
                } else if (rawMatch.endsWith("false")) {
                    map.put(key, "false");
                } else {
                    map.put(key, "");
                }
            }
        }
        return map;
    }

    private static String unescape(String s) {
        return s.replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t");
    }

    public static String doctorToJson(Doctor d) {
        return "{"
                + "\"doctorId\":" + quote(d.getDoctorId()) + ","
                + "\"doctorName\":" + quote(d.getDoctorName()) + ","
                + "\"specialization\":" + quote(d.getSpecialization())
                + "}";
    }

    public static String doctorsToJson(List<Doctor> doctors) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < doctors.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(doctorToJson(doctors.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    public static String patientToJson(Patient p) {
        return "{"
                + "\"patientId\":" + quote(p.getPatientId()) + ","
                + "\"name\":" + quote(p.getName()) + ","
                + "\"age\":" + p.getAge() + ","
                + "\"phoneNumber\":" + quote(p.getPhoneNumber())
                + "}";
    }

    public static String patientsToJson(List<Patient> patients) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < patients.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(patientToJson(patients.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    public static String appointmentToJson(Appointment a) {
        return "{"
                + "\"appointmentId\":" + quote(a.getAppointmentId()) + ","
                + "\"patientId\":" + quote(a.getPatient().getPatientId()) + ","
                + "\"patientName\":" + quote(a.getPatient().getName()) + ","
                + "\"patientPhone\":" + quote(a.getPatient().getPhoneNumber()) + ","
                + "\"doctorId\":" + quote(a.getDoctor().getDoctorId()) + ","
                + "\"doctorName\":" + quote(a.getDoctor().getDoctorName()) + ","
                + "\"specialization\":" + quote(a.getDoctor().getSpecialization()) + ","
                + "\"appointmentDate\":" + quote(a.getAppointmentDate().toString()) + ","
                + "\"appointmentTime\":" + quote(a.getAppointmentTime().toString()) + ","
                + "\"reason\":" + quote(a.getReason()) + ","
                + "\"status\":" + quote(a.getStatus().name())
                + "}";
    }

    public static String appointmentsToJson(List<Appointment> appointments) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < appointments.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(appointmentToJson(appointments.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    public static String stringListToJson(List<String> items) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(quote(items.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    public static String statsToJson(Map<String, Integer> stats) {
        StringBuilder sb = new StringBuilder("{");
        int i = 0;
        for (Map.Entry<String, Integer> entry : stats.entrySet()) {
            if (i++ > 0) sb.append(",");
            sb.append(quote(entry.getKey())).append(":").append(entry.getValue());
        }
        sb.append("}");
        return sb.toString();
    }

    public static String errorToJson(String errorType, String message) {
        return "{"
                + "\"error\":" + quote(errorType) + ","
                + "\"message\":" + quote(message)
                + "}";
    }
}
