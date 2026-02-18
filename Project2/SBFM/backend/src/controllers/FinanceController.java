package controllers;

import models.TransactionRequest;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import services.FinanceService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class FinanceController {

    private final FinanceService financeService;

    public FinanceController(FinanceService financeService) {
        this.financeService = financeService;
    }

    @PostMapping("/transactions/natural")
    public Map<String, Object> saveNaturalTransaction(@RequestBody TransactionRequest request) {
        return financeService.processNaturalEntry(request.getText());
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        return financeService.getDashboard();
    }

    @GetMapping("/people/receivables")
    public List<Map<String, Object>> receivables() {
        return financeService.getReceivables();
    }

    @GetMapping("/people/payables")
    public List<Map<String, Object>> payables() {
        return financeService.getPayables();
    }

    @PostMapping(value = "/scan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> scanBill(@RequestParam("file") MultipartFile file) {
        return financeService.scanAndSuggestTransaction(file);
    }

    @GetMapping("/notifications/run")
    public List<String> runNotifications() {
        return financeService.runPendingReminders();
    }
}
