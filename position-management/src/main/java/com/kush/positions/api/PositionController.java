package com.kush.positions.api;

import com.kush.positions.api.Responses.PositionView;
import com.kush.positions.api.Responses.ProcessingResult;
import com.kush.positions.api.Responses.TransactionView;
import com.kush.positions.domain.Outcome;
import com.kush.positions.service.PositionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Positions", description = "Submit trade transactions and read net positions")
@RestController
@RequestMapping("/api")
public class PositionController {

    private final PositionService service;

    public PositionController(PositionService service) {
        this.service = service;
    }

    @Operation(summary = "Submit a transaction",
            description = "201 when the transaction is applied or recorded as stale, 200 when it is a duplicate.")
    @PostMapping("/transactions")
    public ResponseEntity<ProcessingResult> submit(@Valid @RequestBody TransactionRequest request) {
        Outcome outcome = service.process(request.toInstruction());
        HttpStatus status = outcome == Outcome.DUPLICATE ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(new ProcessingResult(request.tradeId(), request.version(), outcome));
    }

    @Operation(summary = "Net position per security")
    @GetMapping("/positions")
    public List<PositionView> positions() {
        return service.positions().stream().map(PositionView::of).toList();
    }

    @Operation(summary = "Every transaction received, in arrival order, with its outcome")
    @GetMapping("/transactions")
    public List<TransactionView> transactions() {
        return service.transactions().stream().map(TransactionView::of).toList();
    }
}
