package com.kush.positions.api;

import com.kush.positions.domain.Action;
import com.kush.positions.domain.Side;
import com.kush.positions.domain.TradeInstruction;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

@Schema(description = "One INSERT, UPDATE or CANCEL for a trade")
public record TransactionRequest(
        @Schema(example = "1") @NotNull @Positive Long tradeId,
        @Schema(example = "1") @NotNull @Min(1) Integer version,
        @Schema(example = "REL") @NotBlank @Size(max = 20) @Pattern(regexp = "[A-Za-z0-9.\\-]+") String securityCode,
        @Schema(example = "50") @NotNull @Positive Long quantity,
        @Schema(example = "INSERT") @NotNull Action action,
        @Schema(example = "BUY") @NotNull Side side) {

    TradeInstruction toInstruction() {
        return new TradeInstruction(tradeId, version, securityCode, quantity, action, side);
    }
}
