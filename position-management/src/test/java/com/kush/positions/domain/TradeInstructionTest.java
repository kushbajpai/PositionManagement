package com.kush.positions.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TradeInstructionTest {

    @Test
    void buysAddAndSellsSubtract() {
        assertThat(new TradeInstruction(1, 1, "REL", 50, Action.INSERT, Side.BUY).contribution()).isEqualTo(50);
        assertThat(new TradeInstruction(1, 1, "REL", 50, Action.INSERT, Side.SELL).contribution()).isEqualTo(-50);
    }

    @Test
    void cancelContributesNothing() {
        assertThat(new TradeInstruction(1, 2, "REL", 50, Action.CANCEL, Side.BUY).contribution()).isZero();
    }

    @Test
    void securityCodeIsNormalised() {
        assertThat(new TradeInstruction(1, 1, "  rel ", 50, Action.INSERT, Side.BUY).securityCode()).isEqualTo("REL");
    }

    @ParameterizedTest
    @CsvSource({"INSERT,1", "UPDATE,2", "CANCEL,2", "UPDATE,7", "CANCEL,9"})
    void acceptsValidVersions(Action action, int version) {
        var instruction = new TradeInstruction(1, version, "REL", 10, action, Side.BUY);
        assertThatCode(instruction::checkVersionRules).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource({"INSERT,2", "UPDATE,1", "CANCEL,1"})
    void rejectsVersionsThatDoNotFitTheAction(Action action, int version) {
        var instruction = new TradeInstruction(1, version, "REL", 10, action, Side.BUY);
        assertThatThrownBy(instruction::checkVersionRules).isInstanceOf(InvalidInstructionException.class);
    }
}
