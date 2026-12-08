package com.phongkham.server;

import org.json.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * SERVER TCP/IP ĐỘC LẬP (STANDALONE) - PHÒNG KHÁM LÊ LỢI
 * Giao tiếp thuần TCP Socket (java.net.ServerSocket / Socket)
 * Hỗ trợ truyền gói tin Chuỗi (JSON) và File (.txt) trực tiếp qua Socket.
 * Tuyệt đối KHÔNG sử dụng HTTP, HTTPS, API, Microservice.
 */
public class ServerMain {
    public static final int PORT = 8888;
    private static final ExecutorService threadPool = Executors.newCachedThreadPool();
    private static final AtomicBoolean isRunning = new AtomicBoolean(false);
    private static final AtomicInteger connectionCount = new AtomicInteger(0);
    private static final AtomicInteger packetCount = new AtomicInteger(0);
    private static final AtomicInteger fileCount = new AtomicInteger(0);

    private static ServerSocket serverSocket;
    private static String detectedLanIp = "127.0.0.1";

    // Optional Swing UI components
    private static JFrame frame;
    private static JTextArea logArea;
    private static JLabel lblStatus, lblIpPort, lblStats;
    private static JButton btnToggleServer;

    public static void main(String[] args) {
        boolean noGui = false;
        for (String a : args) {
            if ("--nogui".equalsIgnoreCase(a)) {
                noGui = true;
                break;
            }
        }

        ServerDatabase.init();
        detectedLanIp = detectLanIpAddresses();

        if (!noGui && !GraphicsEnvironment.isHeadless()) {
            SwingUtilities.invokeLater(ServerMain::createAndShowGui);
        }

        startServer();
    }

    public static String detectLanIpAddresses() {
        List<String> ips = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                if (!iface.isUp() || iface.isLoopback() || iface.isVirtual()) continue;
                Enumeration<InetAddress> addrs = iface.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        String ip = addr.getHostAddress();
                        if (!ips.contains(ip)) ips.add(ip);
                    }
                }
            }
        } catch (Exception ignored) {}
        if (ips.isEmpty()) {
            try {
                ips.add(InetAddress.getLocalHost().getHostAddress());
            } catch (Exception e) {
                ips.add("127.0.0.1");
            }
        }
        return String.join(" | ", ips);
    }

    private static void createAndShowGui() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        frame = new JFrame("TCP/IP Socket Server (Standalone) - Phòng Khám Lê Lợi");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(860, 580);
        frame.setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        root.setBackground(new Color(241, 245, 249));

        // Top info panel
        JPanel topPanel = new JPanel(new BorderLayout(10, 8));
        topPanel.setBackground(new Color(15, 23, 42));
        topPanel.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel infoLeft = new JPanel(new GridLayout(3, 1, 2, 4));
        infoLeft.setOpaque(false);

        JLabel lblTitle = new JLabel("PHÒNG KHÁM LÊ LỢI - STANDALONE TCP/IP SOCKET SERVER");
        lblTitle.setForeground(Color.WHITE);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));

        lblIpPort = new JLabel("IP LAN: " + detectedLanIp + "  |  Port: " + PORT + "  |  Emulator: 10.0.2.2:" + PORT);
        lblIpPort.setForeground(new Color(56, 189, 248));
        lblIpPort.setFont(new Font("Consolas", Font.BOLD, 13));

        lblStats = new JLabel("Kết nối: 0  |  Gói tin chuỗi: 0  |  File đã gửi: 0");
        lblStats.setForeground(new Color(203, 213, 225));
        lblStats.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        infoLeft.add(lblTitle);
        infoLeft.add(lblIpPort);
        infoLeft.add(lblStats);

        JPanel controlsRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        controlsRight.setOpaque(false);

        lblStatus = new JLabel("● ĐANG CHẠY");
        lblStatus.setForeground(new Color(74, 222, 128));
        lblStatus.setFont(new Font("Segoe UI", Font.BOLD, 13));

        btnToggleServer = new JButton("Dừng Server");
        btnToggleServer.setFocusPainted(false);
        btnToggleServer.addActionListener(e -> {
            if (isRunning.get()) {
                stopServer();
            } else {
                new Thread(ServerMain::startServer).start();
            }
        });

        JButton btnClear = new JButton("Xóa Log");
        btnClear.setFocusPainted(false);
        btnClear.addActionListener(e -> {
            if (logArea != null) logArea.setText("");
        });

        controlsRight.add(lblStatus);
        controlsRight.add(btnToggleServer);
        controlsRight.add(btnClear);

        topPanel.add(infoLeft, BorderLayout.CENTER);
        topPanel.add(controlsRight, BorderLayout.EAST);

        // Log Console Area
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        logArea.setBackground(new Color(15, 23, 42));
        logArea.setForeground(new Color(226, 232, 240));
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Nhật ký kết nối & truyền gói tin TCP Socket (String / File)"));

        root.add(topPanel, BorderLayout.NORTH);
        root.add(scrollPane, BorderLayout.CENTER);
        frame.setContentPane(root);
        frame.setVisible(true);
    }

    public static void startServer() {
        if (isRunning.get()) return;
        detectedLanIp = detectLanIpAddresses();
        isRunning.set(true);
        updateGuiStatus();

        log("=================================================================");
        log("   TCP/IP SOCKET SERVER (STANDALONE) - PHÒNG KHÁM LÊ LỢI");
        log("   [IP MÁY CHỦ LAN] : " + detectedLanIp);
        log("   [IP LOCAL / EMU] : 127.0.0.1 (Máy ảo Android: 10.0.2.2)");
        log("   [SOCKET PORT]    : " + PORT);
        log("=================================================================");

        try {
            serverSocket = new ServerSocket(PORT);
            log("[SERVER READY] ServerSocket đang lắng nghe tại 0.0.0.0:" + PORT);

            while (isRunning.get()) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    int totalConn = connectionCount.incrementAndGet();
                    updateGuiStatus();
                    log("[TCP CONNECT #" + totalConn + "] Client kết nối từ: " + clientSocket.getRemoteSocketAddress());
                    threadPool.execute(new ClientHandler(clientSocket));
                } catch (SocketException se) {
                    if (!isRunning.get()) break;
                    log("[SOCKET NOTICE] " + se.getMessage());
                }
            }
        } catch (IOException e) {
            log("[SERVER ERROR] Không thể mở ServerSocket cổng " + PORT + ": " + e.getMessage());
            isRunning.set(false);
            updateGuiStatus();
        }
    }

    public static void stopServer() {
        isRunning.set(false);
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {}
        log("[SERVER STOPPED] Đã đóng ServerSocket cổng " + PORT);
        updateGuiStatus();
    }

    private static void updateGuiStatus() {
        if (frame == null) return;
        SwingUtilities.invokeLater(() -> {
            if (isRunning.get()) {
                lblStatus.setText("● ĐANG CHẠY");
                lblStatus.setForeground(new Color(74, 222, 128));
                btnToggleServer.setText("Dừng Server");
            } else {
                lblStatus.setText("● ĐÃ DỪNG");
                lblStatus.setForeground(new Color(248, 113, 113));
                btnToggleServer.setText("Bật Server");
            }
            lblIpPort.setText("IP LAN: " + detectedLanIp + "  |  Port: " + PORT + "  |  Emulator: 10.0.2.2:" + PORT);
            lblStats.setText("Kết nối: " + connectionCount.get()
                    + "  |  Gói tin chuỗi: " + packetCount.get()
                    + "  |  File đã gửi: " + fileCount.get());
        });
    }

    private static synchronized void log(String msg) {
        String time = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
        String full = "[" + time + "] " + msg;
        System.out.println(full);
        if (logArea != null) {
            SwingUtilities.invokeLater(() -> {
                logArea.append(full + "\n");
                logArea.setCaretPosition(logArea.getDocument().getLength());
            });
        }
    }

    private static String readLineUtf8(InputStream in) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) != -1) {
            if (b == '\n') break;
            if (b != '\r') baos.write(b);
        }
        if (b == -1 && baos.size() == 0) return null;
        return new String(baos.toByteArray(), StandardCharsets.UTF_8);
    }

    static class ClientHandler implements Runnable {
        private final Socket socket;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            String remote = String.valueOf(socket.getRemoteSocketAddress());
            try {
                InputStream in = socket.getInputStream();
                OutputStream out = socket.getOutputStream();

                String inputLine;
                while ((inputLine = readLineUtf8(in)) != null) {
                    if (inputLine.trim().isEmpty()) continue;
                    packetCount.incrementAndGet();
                    log("[TCP RECV <-] " + remote + " : " + inputLine);

                    JSONObject request = new JSONObject(inputLine);
                    String action = request.optString("action", "");
                    JSONObject data = request.optJSONObject("data");
                    if (data == null) data = new JSONObject();

                    // Hỗ trợ truyền FILE trực tiếp qua TCP Socket
                    if ("DOWNLOAD_RECORD_FILE".equals(action) || "DOWNLOAD_REPORT_FILE".equals(action)) {
                        File exportFile = "DOWNLOAD_RECORD_FILE".equals(action)
                                ? ServerDatabase.generateMedicalRecordFile(data.optInt("appointmentId"))
                                : ServerDatabase.generateRevenueReportFile();
                        byte[] fileBytes = Files.readAllBytes(exportFile.toPath());
                        String header = "FILE:" + exportFile.getName() + ":" + fileBytes.length + "\n";
                        out.write(header.getBytes(StandardCharsets.UTF_8));
                        out.write(fileBytes);
                        out.flush();
                        fileCount.incrementAndGet();
                        updateGuiStatus();
                        log("[TCP FILE SEND ->] " + remote + " : " + exportFile.getName() + " (" + fileBytes.length + " bytes)");
                        continue;
                    }

                    JSONObject response = handleAction(action, data);
                    String responseStr = response.toString();

                    out.write((responseStr + "\n").getBytes(StandardCharsets.UTF_8));
                    out.flush();
                    updateGuiStatus();
                    String preview = responseStr.length() > 260 ? responseStr.substring(0, 260) + "..." : responseStr;
                    log("[TCP SEND ->] " + remote + " : " + preview);
                }
            } catch (Exception e) {
                log("[TCP DISCONNECT] " + remote + " (" + e.getMessage() + ")");
            } finally {
                try { socket.close(); } catch (IOException ignored) {}
            }
        }

        private JSONObject handleAction(String action, JSONObject data) {
            JSONObject res = new JSONObject();
            try {
                switch (action) {
                    case "PING":
                        return ServerDatabase.ping(detectedLanIp, PORT);
                    case "LOGIN":
                        return ServerDatabase.login(data.optString("account"), data.optString("password"));
                    case "REGISTER":
                        return ServerDatabase.register(data);
                    case "GET_SPECIALTIES":
                        return ServerDatabase.getSpecialties();
                    case "GET_DOCTORS":
                        return ServerDatabase.getDoctors(data.optString("keyword"), data.optInt("specialtyId", 0));
                    case "GET_DOCTOR_BY_USER":
                        return ServerDatabase.getDoctorByUser(data.optInt("userId"));
                    case "UPDATE_DOCTOR":
                        return ServerDatabase.updateDoctor(data);
                    case "GET_AVAILABLE_SLOTS":
                        return ServerDatabase.getAvailableSlots(data.optInt("doctorId"), data.optString("date"), false);
                    case "GET_ALL_SLOTS_FOR_DOCTOR":
                        return ServerDatabase.getAvailableSlots(data.optInt("doctorId"), data.optString("date"), true);
                    case "REGISTER_DOCTOR_LEAVE":
                        return ServerDatabase.registerDoctorLeave(data.optInt("doctorId"), data.optString("date"), data.optString("reason"));
                    case "CHECK_DOCTOR_LEAVE": {
                        JSONObject r = new JSONObject();
                        r.put("status", "SUCCESS");
                        r.put("isOnLeave", ServerDatabase.isDoctorOnLeaveInternal(data.optInt("doctorId"), data.optString("date")));
                        return r;
                    }
                    case "TOGGLE_SLOT":
                        return ServerDatabase.toggleSlot(data.optInt("doctorId"), data.optString("date"), data.optString("slotTime"), data.optBoolean("isAvailable"));
                    case "SET_DAY_SLOTS":
                        return ServerDatabase.setDaySlots(data.optInt("doctorId"), data.optString("date"), data.optBoolean("isAvailable"));
                    case "ADD_CUSTOM_SLOT":
                        return ServerDatabase.addCustomSlot(data.optInt("doctorId"), data.optString("date"), data.optString("slotTime"));
                    case "BOOK_APPOINTMENT":
                        return ServerDatabase.bookAppointment(data);
                    case "GET_PATIENT_APPOINTMENTS":
                        return ServerDatabase.getPatientAppointments(data.optInt("patientId"));
                    case "GET_DOCTOR_APPOINTMENTS":
                        return ServerDatabase.getDoctorAppointments(data.optInt("doctorId"), data.optString("date"));
                    case "GET_ALL_APPOINTMENTS":
                        return ServerDatabase.getAllAppointments(data.optString("date"));
                    case "UPDATE_APPOINTMENT_STATUS":
                        return ServerDatabase.updateStatus(data.optInt("appointmentId"), data.optString("status"), data.optString("reason"));
                    case "CHECK_IN_PATIENT":
                        return ServerDatabase.checkInPatient(data.optInt("appointmentId"), data.optString("date"));
                    case "SAVE_MEDICAL_RECORD":
                        return ServerDatabase.saveMedicalRecord(data);
                    case "GET_MEDICAL_RECORD":
                        return ServerDatabase.getMedicalRecord(data.optInt("appointmentId"));
                    case "GET_PATIENT_RECORDS":
                        return ServerDatabase.getPatientMedicalRecords(data.optInt("patientId"));
                    case "CREATE_INVOICE":
                        return ServerDatabase.createInvoice(data);
                    case "GET_ALL_INVOICES":
                        return ServerDatabase.getAllInvoices();
                    case "UPDATE_INVOICE_STATUS":
                        return ServerDatabase.updateInvoiceStatus(data.optInt("invoiceId"), data.optString("status"), data.optString("paymentMethod"));
                    case "GET_OWNER_STATS":
                        return ServerDatabase.getOwnerStats();
                    case "GET_STAFF_SCHEDULES":
                        return ServerDatabase.getStaffSchedules(data.optString("date"));
                    case "GET_USERS":
                        return ServerDatabase.getUsers();
                    case "ADD_REVIEW":
                        return ServerDatabase.addReview(data);
                    case "GET_AUDIT_LOGS":
                        return ServerDatabase.getAuditLogs();
                    default:
                        res.put("status", "ERROR");
                        res.put("message", "Hành động không hợp lệ: " + action);
                        return res;
                }
            } catch (Exception e) {
                res.put("status", "ERROR");
                res.put("message", "Lỗi xử lý nghiệp vụ Server: " + e.getMessage());
                return res;
            }
        }
    }
}
