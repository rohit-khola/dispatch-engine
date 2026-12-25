package com.tomato.dispatch_engine.evaluation;

import jakarta.annotation.PostConstruct;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/eval")
@ConditionalOnProperty(
        name = "app.eval.enabled",
        havingValue = "true"
)
public class EvalController {

    @PostConstruct
    public void init() {
        System.out.println("EvalController initialized successfully");
    }

    private EvalService evalService;

    public EvalController(EvalService evalService)
    {
        this.evalService = evalService;
    }

    @PostMapping("/actors")
    public ResponseEntity<EvalResponse> createActors(@Valid @RequestBody EvalRequest request)
    {
        return ResponseEntity.ok(evalService.registerUser(request));
    }
}
