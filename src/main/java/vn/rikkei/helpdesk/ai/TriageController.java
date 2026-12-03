package vn.rikkei.helpdesk.ai;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
public class TriageController {
    private final TriageService service;
    public TriageController(TriageService service) { this.service = service; }

    @PostMapping("/triage")
    public TriageResponse triage(@Valid @RequestBody TriageRequest request) {
        return service.triage(request);
    }
}
