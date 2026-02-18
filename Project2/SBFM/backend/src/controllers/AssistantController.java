package controllers;

import models.AssistantRequest;
import models.AssistantResponse;
import org.springframework.web.bind.annotation.*;
import services.FinanceService;

@RestController
@RequestMapping("/api/assistant")
@CrossOrigin(origins = "*")
public class AssistantController {

    private final FinanceService financeService;

    public AssistantController(FinanceService financeService) {
        this.financeService = financeService;
    }

    @PostMapping("/ask")
    public AssistantResponse ask(@RequestBody AssistantRequest request) {
        String answer = financeService.answerQuestion(request.getQuestion());
        return new AssistantResponse(answer);
    }
}
