package services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@Service
public class AiBridgeService {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public Map<String, Object> classifyText(String text) {
        try {
            ProcessBuilder pb = new ProcessBuilder("python", "../ai/ai_classifier.py", "classify", text);
            pb.redirectErrorStream(true);
            Process process = pb.start();

            BufferedReader br = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
            String output = br.readLine();
            process.waitFor();

            if (output == null || output.isBlank()) {
                return fallback(text);
            }
            return objectMapper.readValue(output, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            return fallback(text);
        }
    }

    public String askAssistant(String question, String contextJson) {
        try {
            ProcessBuilder pb = new ProcessBuilder("python", "../ai/ai_classifier.py", "ask", question, contextJson);
            pb.redirectErrorStream(true);
            Process process = pb.start();

            BufferedReader br = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
            String output = br.readLine();
            process.waitFor();

            if (output == null || output.isBlank()) {
                return "I could not generate an answer now.";
            }
            Map<String, Object> result = objectMapper.readValue(output, new TypeReference<Map<String, Object>>() {});
            return String.valueOf(result.getOrDefault("answer", "No answer"));
        } catch (Exception ex) {
            return "Assistant is unavailable. Error: " + ex.getMessage();
        }
    }

    public String readBillText(String tempFilePath) {
        try {
            ProcessBuilder pb = new ProcessBuilder("python", "../ai/ocr_reader.py", tempFilePath);
            pb.redirectErrorStream(true);
            Process process = pb.start();

            BufferedReader br = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
            String output = br.readLine();
            process.waitFor();

            if (output == null || output.isBlank()) {
                return "";
            }

            Map<String, Object> result = objectMapper.readValue(output, new TypeReference<Map<String, Object>>() {});
            return String.valueOf(result.getOrDefault("text", ""));
        } catch (Exception ex) {
            return "";
        }
    }

    private Map<String, Object> fallback(String text) {
        Map<String, Object> map = new HashMap<>();
        map.put("description", text);
        map.put("type", text.toLowerCase().contains("paid") ? "expense" : "income");
        map.put("amount", 0);
        map.put("instrument", text.toLowerCase().contains("bank") ? "bank" : "cash");
        map.put("counterpartyType", "none");
        map.put("counterparty", "");
        return map;
    }
}
