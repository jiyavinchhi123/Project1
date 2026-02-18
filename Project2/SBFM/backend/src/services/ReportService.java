package services;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    private final DatabaseService databaseService;

    public ReportService(DatabaseService databaseService) {
        this.databaseService = databaseService;
    }

    public byte[] generatePdf(String reportType) {
        Map<String, Object> summary = fetchSummary();

        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            Document document = new Document(PageSize.A4);
            PdfWriter.getInstance(document, output);
            document.open();

            document.add(new Paragraph("Smart Business Finance Manager"));
            document.add(new Paragraph("Report: " + cleanType(reportType)));
            document.add(new Paragraph("Date: " + LocalDate.now()));
            document.add(new Paragraph(" "));

            document.add(new Paragraph("Cash Balance: " + summary.get("cash")));
            document.add(new Paragraph("Bank Balance: " + summary.get("bank")));
            document.add(new Paragraph("Month Profit: " + summary.get("profit")));
            document.add(new Paragraph("Money To Receive: " + summary.get("receive")));
            document.add(new Paragraph("Money To Pay: " + summary.get("pay")));

            document.close();

            saveReportRecord(reportType, output.size());
            return output.toByteArray();
        } catch (Exception ex) {
            throw new RuntimeException("PDF generation failed: " + ex.getMessage(), ex);
        }
    }

    private Map<String, Object> fetchSummary() {
        List<Map<String, Object>> cb = databaseService.query("SELECT cash_balance, bank_balance, month_profit FROM cash_bank WHERE id = 1", List.of());
        List<Map<String, Object>> rc = databaseService.query("SELECT IFNULL(SUM(balance_due),0) AS total FROM customers", List.of());
        List<Map<String, Object>> sp = databaseService.query("SELECT IFNULL(SUM(balance_due),0) AS total FROM suppliers", List.of());

        return Map.of(
                "cash", cb.get(0).get("cash_balance"),
                "bank", cb.get(0).get("bank_balance"),
                "profit", cb.get(0).get("month_profit"),
                "receive", rc.get(0).get("total"),
                "pay", sp.get(0).get("total")
        );
    }

    private void saveReportRecord(String reportType, int bytes) {
        databaseService.executeInsert(
                "INSERT INTO reports (report_type, generated_on, file_size) VALUES (?, NOW(), ?)",
                List.of(cleanType(reportType), bytes)
        );
    }

    private String cleanType(String raw) {
        return switch (raw.toLowerCase()) {
            case "profit-loss" -> "Profit & Loss";
            case "balance-sheet" -> "Balance Sheet";
            case "cash-flow" -> "Cash Flow";
            default -> "General";
        };
    }
}
