package com.kush.positions.service;

import static com.kush.positions.domain.Action.CANCEL;
import static com.kush.positions.domain.Action.INSERT;
import static com.kush.positions.domain.Action.UPDATE;
import static com.kush.positions.domain.Side.BUY;
import static com.kush.positions.domain.Side.SELL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kush.positions.domain.*;
import com.kush.positions.persistence.Position;
import com.kush.positions.persistence.PositionRepository;
import com.kush.positions.persistence.TradeRepository;
import com.kush.positions.persistence.TradeTransactionRepository;
import java.util.*;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** The business rules, run against the real service and an H2 database. */
@SpringBootTest
class PositionRulesTest {

    @Autowired PositionService service;
    @Autowired TradeTransactionRepository transactions;
    @Autowired TradeRepository trades;
    @Autowired PositionRepository positions;

    @BeforeEach
    void clean() {
        transactions.deleteAll();
        trades.deleteAll();
        positions.deleteAll();
    }

    private Outcome submit(long trade, int version, String security, long qty, Action action, Side side) {
        return service.process(new TradeInstruction(trade, version, security, qty, action, side));
    }

    private Map<String, Long> positionMap() {
        return service.positions().stream().collect(Collectors.toMap(Position::getSecurityCode, Position::getQuantity));
    }

    /** The textbook example: three securities, one update, one cancel. */
    static final List<TradeInstruction> EXAMPLE = List.of(
            new TradeInstruction(1, 1, "REL", 50, INSERT, BUY),
            new TradeInstruction(2, 1, "ITC", 40, INSERT, SELL),
            new TradeInstruction(3, 1, "INF", 70, INSERT, BUY),
            new TradeInstruction(1, 2, "REL", 60, UPDATE, BUY),
            new TradeInstruction(2, 2, "ITC", 30, CANCEL, BUY),
            new TradeInstruction(4, 1, "INF", 20, INSERT, SELL));

    static final Map<String, Long> EXAMPLE_RESULT = Map.of("REL", 60L, "ITC", 0L, "INF", 50L);

    @Test
    void textbookExampleInOrder() {
        EXAMPLE.forEach(service::process);
        assertThat(positionMap()).isEqualTo(EXAMPLE_RESULT);
    }

    @ParameterizedTest(name = "arrival order seed {0}")
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12})
    void resultDoesNotDependOnArrivalOrder(long seed) {
        List<TradeInstruction> shuffled = new ArrayList<>(EXAMPLE);
        Collections.shuffle(shuffled, new Random(seed));
        shuffled.forEach(service::process);
        assertThat(positionMap()).isEqualTo(EXAMPLE_RESULT);
    }

    @Test
    void buysAndSellsNetOffAcrossTrades() {
        submit(1, 1, "TCS", 100, INSERT, BUY);
        submit(2, 1, "TCS", 30, INSERT, SELL);
        assertThat(positionMap()).containsEntry("TCS", 70L);
    }

    @Test
    void updateReplacesQuantityAndSide() {
        submit(1, 1, "TCS", 100, INSERT, BUY);
        submit(1, 2, "TCS", 40, UPDATE, SELL);
        assertThat(positionMap()).containsEntry("TCS", -40L);
    }

    @Test
    void updateCanMoveATradeToAnotherSecurity() {
        submit(1, 1, "TCS", 100, INSERT, BUY);
        submit(1, 2, "WIPRO", 100, UPDATE, BUY);
        assertThat(positionMap()).containsEntry("TCS", 0L).containsEntry("WIPRO", 100L);
    }

    @Test
    void cancelRemovesTheTradeButKeepsTheSecurityAtZero() {
        submit(1, 1, "TCS", 100, INSERT, BUY);
        submit(1, 2, "TCS", 100, CANCEL, BUY);
        assertThat(positionMap()).isEqualTo(Map.of("TCS", 0L));
    }

    @Test
    void updateArrivingBeforeInsertWinsAndTheLateInsertIsStale() {
        assertThat(submit(1, 2, "TCS", 60, UPDATE, BUY)).isEqualTo(Outcome.APPLIED);
        assertThat(submit(1, 1, "TCS", 50, INSERT, BUY)).isEqualTo(Outcome.STALE);
        assertThat(positionMap()).containsEntry("TCS", 60L);
    }

    @Test
    void cancelArrivingBeforeInsertLeavesNothing() {
        submit(1, 2, "TCS", 50, CANCEL, BUY);
        submit(1, 1, "TCS", 50, INSERT, BUY);
        assertThat(positionMap()).isEqualTo(Map.of("TCS", 0L));
    }

    @Test
    void olderVersionIsRecordedAsStaleWithoutChangingPositions() {
        submit(1, 1, "TCS", 100, INSERT, BUY);
        submit(1, 3, "TCS", 30, UPDATE, BUY);
        assertThat(submit(1, 2, "TCS", 999, UPDATE, BUY)).isEqualTo(Outcome.STALE);
        assertThat(positionMap()).containsEntry("TCS", 30L);
        assertThat(service.transactions()).extracting(t -> t.getOutcome())
                .containsExactly(Outcome.APPLIED, Outcome.APPLIED, Outcome.STALE);
    }

    @Test
    void resubmittingTheSameVersionIsIdempotent() {
        assertThat(submit(1, 1, "TCS", 100, INSERT, BUY)).isEqualTo(Outcome.APPLIED);
        assertThat(submit(1, 1, "TCS", 100, INSERT, BUY)).isEqualTo(Outcome.DUPLICATE);
        assertThat(positionMap()).containsEntry("TCS", 100L);
        assertThat(service.transactions()).hasSize(1);
    }

    @Test
    void invalidVersionIsRejectedBeforeAnythingIsStored() {
        assertThatThrownBy(() -> submit(1, 2, "TCS", 100, INSERT, BUY)).isInstanceOf(InvalidInstructionException.class);
        assertThat(service.transactions()).isEmpty();
        assertThat(service.positions()).isEmpty();
    }
}
