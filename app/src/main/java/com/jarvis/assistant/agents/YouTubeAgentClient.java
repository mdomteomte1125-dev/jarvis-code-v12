package com.jarvis.assistant.agents;

import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class YouTubeAgentClient {
    private static final String BASE_URL = "http://127.0.0.1:5678";

    public static String triggerAgents(String topic, String channelId) throws Exception {
        JSONObject payload = new JSONObject();
        payload.put("topic", topic);
        payload.put("channelId", channelId);
        return postJson(BASE_URL + "/webhook/youtube-agents", payload.toString());
    }

    public static String sendApproval(String jobId, String action, String commentId) throws Exception {
        JSONObject payload = new JSONObject();
        payload.put("job_id", jobId);
        payload.put("action", action);
        if (commentId != null) payload.put("comment_id", commentId);
        return postJson(BASE_URL + "/webhook/youtube-approval", payload.toString());
    }

    private static String postJson(String endpoint, String jsonBody) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(120000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");

        try (OutputStream os = conn.getOutputStream()) {
            os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
        }

        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
        }
        conn.disconnect();
        if (code < 200 || code >= 300) throw new RuntimeException("HTTP " + code + ": " + sb);
        return sb.toString();
    }
}
