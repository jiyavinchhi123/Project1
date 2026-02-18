package services;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.*;

@Service
public class FinanceService {

    private final DatabaseService databaseService;
    private final AiBridgeService aiBridgeService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public FinanceService(DatabaseService databaseService, AiBridgeService aiBridgeService) {
        this.databaseService = databaseService;
        this.aiBridgeService = aiBridgeService;
    }

    public Map<String, Object> processNaturalEntry(String text) {
        Map<String, Object> aiData = aiBridgeService.classifyText(text);

        double amount = toDouble(aiData.get("amount"));
        String type = String.valueOf(aiData.getOrDefault("type", "expense"));
        String instrument = String.valueOf(aiData.getOrDefault("instrument", "cash"));
        String counterpartyType = String.valueOf(aiData.getOrDefault("counterpartyType", "none"));
        String counterparty = String.valueOf(aiData.getOrDefault("counterparty", ""));
        String description = String.valueOf(aiData.getOrDefault("description", text));

        int transactionId = databaseService.executeInsert(
                "INSERT INTO transactions (description, amount, flow_type, payment_mode, counterparty_name, counterparty_type) VALUES (?, ?, ?, ?, ?, ?)",
                Arrays.asList(description, amount, type, instrument, counterparty, counterpartyType)
        );

        updateCashBank(instrument, type, amount);
        updateProfit(type, amount);
        updatePeople(counterpartyType, counterparty, type, amount);

        Map<String, Object> result = new HashMap<>();
        result.put("id", transactionId);
        result.put("description", description);
        result.put("amount", amount);
        result.put("type", type);
        result.put("instrument", instrument);
        return result;
    }

    public Map<String, Object> getDashboard() {
        Map<String, Object> map = new HashMap<>();

        List<Map<String, Object>> cashBank = databaseService.query("SELECT cash_balance, bank_balance, month_profit FROM cash_bank WHERE id = 1", List.of());
        List<Map<String, Object>> receive = databaseService.query("SELECT IFNULL(SUM(balance_due), 0) AS total FROM customers", List.of());
        List<Map<String, Object>> pay = databaseService.query("SELECT IFNULL(SUM(balance_due), 0) AS total FROM suppliers", List.of());

        if (!cashBank.isEmpty()) {
            map.put("cashBalance", toDouble(cashBank.get(0).get("cash_balance")));
            map.put("bankBalance", toDouble(cashBank.get(0).get("bank_balance")));
            map.put("monthProfit", toDouble(cashBank.get(0).get("month_profit")));
        } else {
            map.put("cashBalance", 0);
            map.put("bankBalance", 0);
            map.put("monthProfit", 0);
        }

        map.put("willReceive", toDouble(receive.get(0).get("total")));
        map.put("needToPay", toDouble(pay.get(0).get("total")));

        return map;
    }

    public List<Map<String, Object>> getReceivables() {
        return databaseService.query("SELECT id, name, balance_due AS amount FROM customers WHERE balance_due > 0 ORDER BY balance_due DESC", List.of());
    }

    public List<Map<String, Object>> getPayables() {
        return databaseService.query("SELECT id, name, balance_due AS amount FROM suppliers WHERE balance_due > 0 ORDER BY balance_due DESC", List.of());
    }

    public Map<String, Object> scanAndSuggestTransaction(MultipartFile file) {
        Map<String, Object> result = new HashMap<>();
        try {
            File temp = File.createTempFile("sbfm_upload_", "_" + file.getOriginalFilename());
            file.transferTo(temp);

            String text = aiBridgeService.readBillText(temp.getAbsolutePath());
            if (text == null || text.isBlank()) {
                result.put("suggestedText", "");
                result.put("message", "Could not read file");
                return result;
            }

            result.put("suggestedText", text.trim());
            result.put("message", "Review and save this line.");
            return result;
        } catch (Exception ex) {
            result.put("suggestedText", "");
            result.put("message", "Scan failed: " + ex.getMessage());
            return result;
        }
    }

    public List<String> runPendingReminders() {
        List<String> messages = new ArrayList<>();

        List<Map<String, Object>> receivables = getReceivables();
        for (Map<String, Object> row : receivables) {
            String msg = "Reminder: " + row.get("name") + " needs to pay " + row.get("amount");
            messages.add(msg);
            System.out.println("[Mock WhatsApp] " + msg);
        }

        List<Map<String, Object>> payables = getPayables();
        for (Map<String, Object> row : payables) {
            String msg = "Reminder: You need to pay " + row.get("name") + " amount " + row.get("amount");
            messages.add(msg);
            System.out.println("[Mock WhatsApp] " + msg);
        }

        return messages;
    }

    public String answerQuestion(String question) {
        Map<String, Object> snapshot = getDashboard();
        snapshot.put("receivables", getReceivables());
        snapshot.put("payables", getPayables());

        try {
            String context = objectMapper.writeValueAsString(snapshot);
            return aiBridgeService.askAssistant(question, context);
        } catch (Exception ex) {
            return "Could not answer right now.";
        }
    }

    private void updateCashBank(String instrument, String type, double amount) {
        String field = instrument.equalsIgnoreCase("bank") ? "bank_balance" : "cash_balance";

        if (type.equalsIgnoreCase("income") || type.equalsIgnoreCase("received")) {
            databaseService.executeUpdate("UPDATE cash_bank SET " + field + " = " + field + " + ? WHERE id = 1", List.of(amount));
        } else {
            databaseService.executeUpdate("UPDATE cash_bank SET " + field + " = " + field + " - ? WHERE id = 1", List.of(amount));
        }
    }

    private void updateProfit(String type, double amount) {
        if (type.equalsIgnoreCase("income") || type.equalsIgnoreCase("sale") || type.equalsIgnoreCase("received")) {
            databaseService.executeUpdate("UPDATE cash_bank SET month_profit = month_profit + ? WHERE id = 1", List.of(amount));
        } else {
            databaseService.executeUpdate("UPDATE cash_bank SET month_profit = month_profit - ? WHERE id = 1", List.of(amount));
        }
    }

    private void updatePeople(String counterpartyType, String name, String type, double amount) {
        if (name == null || name.isBlank() || counterpartyType.equals("none")) {
            return;
        }

        if (counterpartyType.equals("customer")) {
            ensureCustomer(name);
            if (type.equals("income") || type.equals("sale")) {
                databaseService.executeUpdate("UPDATE customers SET balance_due = balance_due + ? WHERE name = ?", List.of(amount, name));
            } else if (type.equals("received")) {
                databaseService.executeUpdate("UPDATE customers SET balance_due = GREATEST(balance_due - ?, 0) WHERE name = ?", List.of(amount, name));
            }
        }

        if (counterpartyType.equals("supplier")) {
            ensureSupplier(name);
            if (type.equals("expense")) {
                databaseService.executeUpdate("UPDATE suppliers SET balance_due = balance_due + ? WHERE name = ?", List.of(amount, name));
            } else if (type.equals("paid")) {
                databaseService.executeUpdate("UPDATE suppliers SET balance_due = GREATEST(balance_due - ?, 0) WHERE name = ?", List.of(amount, name));
            }
        }
    }

    private void ensureCustomer(String name) {
        List<Map<String, Object>> rows = databaseService.query("SELECT id FROM customers WHERE name = ?", List.of(name));
        if (rows.isEmpty()) {
            databaseService.executeInsert("INSERT INTO customers (name, balance_due) VALUES (?, 0)", List.of(name));
        }
    }

    private void ensureSupplier(String name) {
        List<Map<String, Object>> rows = databaseService.query("SELECT id FROM suppliers WHERE name = ?", List.of(name));
        if (rows.isEmpty()) {
            databaseService.executeInsert("INSERT INTO suppliers (name, balance_due) VALUES (?, 0)", List.of(name));
        }
    }

    private double toDouble(Object value) {
        if (value == null) return 0;
        if (value instanceof Number) return ((Number) value).doubleValue();
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (Exception ex) {
            return 0;
        }
    }
}
