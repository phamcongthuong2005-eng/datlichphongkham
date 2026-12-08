package com.phongkham.app.network;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * TCP CLIENT CHO ANDROID (MÔN LẬP TRÌNH MẠNG)
 * Giao tiếp thuần TCP/IP Socket với Java Server độc lập (Standalone) qua cổng 8888.
 * Hỗ trợ gửi/nhận gói tin Chuỗi (JSON) và tải File trực tiếp qua Socket.
 * Emulator IP: 10.0.2.2 | Thiết bị thật: IP mạng LAN của máy tính chạy Server.
 */
public class TcpClient {
    private static final String TAG = "TcpClient";
    private static final String PREF_NAME = "ClinicTcpConfig";
    private static final String KEY_SERVER_IP = "server_ip";
    private static final String KEY_SERVER_PORT = "server_port";

    public static String SERVER_IP = "10.0.2.2";
    public static int SERVER_PORT = 8888;
    private static final int TIMEOUT_MS = 5000;

    private static final ExecutorService networkExecutor = Executors.newCachedThreadPool();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static boolean initialized = false;

    public interface ResponseCallback {
        void onSuccess(JSONObject response);
        void onError(String errorMessage);
    }

    public interface FileCallback {
        void onSuccess(File file);
        void onError(String errorMessage);
    }

    public static synchronized void init(Context context) {
        if (initialized || context == null) return;
        SharedPreferences pref = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        SERVER_IP = pref.getString(KEY_SERVER_IP, "10.0.2.2");
        SERVER_PORT = pref.getInt(KEY_SERVER_PORT, 8888);
        initialized = true;
    }

    public static synchronized void setServerConfig(Context context, String ip, int port) {
        SERVER_IP = (ip == null || ip.trim().isEmpty()) ? "10.0.2.2" : ip.trim();
        SERVER_PORT = port > 0 ? port : 8888;
        initialized = true;
        if (context != null) {
            SharedPreferences pref = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            pref.edit()
                    .putString(KEY_SERVER_IP, SERVER_IP)
                    .putInt(KEY_SERVER_PORT, SERVER_PORT)
                    .apply();
        }
    }

    public static String getServerDisplay() {
        return SERVER_IP + ":" + SERVER_PORT;
    }

    public static void ping(ResponseCallback callback) {
        sendRequest("PING", new JSONObject(), callback);
    }

    public static void sendRequest(String action, JSONObject data, ResponseCallback callback) {
        networkExecutor.execute(() -> {
            Socket socket = null;
            try {
                JSONObject request = new JSONObject();
                request.put("action", action);
                request.put("data", data != null ? data : new JSONObject());

                Log.d(TAG, "[TCP SEND -> " + SERVER_IP + ":" + SERVER_PORT + "] " + request.toString());

                socket = new Socket();
                socket.connect(new InetSocketAddress(SERVER_IP, SERVER_PORT), TIMEOUT_MS);
                socket.setSoTimeout(TIMEOUT_MS);

                OutputStream out = socket.getOutputStream();
                InputStream in = socket.getInputStream();

                out.write((request.toString() + "\n").getBytes(StandardCharsets.UTF_8));
                out.flush();

                String responseLine = readLineUtf8(in);
                Log.d(TAG, "[TCP RECV <-] " + responseLine);

                if (responseLine != null && !responseLine.trim().isEmpty()) {
                    JSONObject resObj = new JSONObject(responseLine);
                    mainHandler.post(() -> {
                        if ("SUCCESS".equals(resObj.optString("status"))) {
                            callback.onSuccess(resObj);
                        } else {
                            callback.onError(resObj.optString("message", "Lỗi phản hồi từ Server TCP"));
                        }
                    });
                } else {
                    mainHandler.post(() -> callback.onError("Không nhận được phản hồi từ Server TCP (" + getServerDisplay() + ")"));
                }
            } catch (Exception e) {
                Log.w(TAG, "Lỗi kết nối Server TCP: " + e.getMessage());
                mainHandler.post(() -> callback.onError(
                        "Không thể kết nối Server TCP (" + getServerDisplay() + "). Hãy kiểm tra Server đã bật chưa!"));
            } finally {
                if (socket != null) {
                    try { socket.close(); } catch (Exception ignored) {}
                }
            }
        });
    }

    public static void downloadFile(String action, JSONObject data, File destDir, FileCallback callback) {
        networkExecutor.execute(() -> {
            Socket socket = null;
            try {
                JSONObject request = new JSONObject();
                request.put("action", action);
                request.put("data", data != null ? data : new JSONObject());

                socket = new Socket();
                socket.connect(new InetSocketAddress(SERVER_IP, SERVER_PORT), TIMEOUT_MS);
                socket.setSoTimeout(10000);

                OutputStream out = socket.getOutputStream();
                InputStream in = socket.getInputStream();

                out.write((request.toString() + "\n").getBytes(StandardCharsets.UTF_8));
                out.flush();

                String header = readLineUtf8(in);
                if (header == null || !header.startsWith("FILE:")) {
                    String err = (header != null && header.startsWith("{"))
                            ? new JSONObject(header).optString("message", "Lỗi tải file từ Server")
                            : "Server không trả về định dạng FILE hợp lệ";
                    mainHandler.post(() -> callback.onError(err));
                    return;
                }

                // Format: FILE:<filename>:<byteLength>
                String[] parts = header.split(":", 3);
                if (parts.length < 3) {
                    mainHandler.post(() -> callback.onError("Header FILE không hợp lệ: " + header));
                    return;
                }

                String fileName = parts[1];
                int expectedBytes = Integer.parseInt(parts[2].trim());

                if (!destDir.exists()) destDir.mkdirs();
                File outFile = new File(destDir, fileName);

                try (FileOutputStream fos = new FileOutputStream(outFile)) {
                    byte[] buffer = new byte[4096];
                    int remaining = expectedBytes;
                    while (remaining > 0) {
                        int read = in.read(buffer, 0, Math.min(buffer.length, remaining));
                        if (read == -1) break;
                        fos.write(buffer, 0, read);
                        remaining -= read;
                    }
                    fos.flush();
                }

                mainHandler.post(() -> callback.onSuccess(outFile));
            } catch (Exception e) {
                Log.w(TAG, "Lỗi tải file TCP: " + e.getMessage());
                mainHandler.post(() -> callback.onError(
                        "Không thể tải file từ Server TCP (" + getServerDisplay() + "): " + e.getMessage()));
            } finally {
                if (socket != null) {
                    try { socket.close(); } catch (Exception ignored) {}
                }
            }
        });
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
}
