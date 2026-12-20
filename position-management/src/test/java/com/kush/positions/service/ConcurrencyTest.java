package com.kush.positions.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.kush.positions.domain.Action;
import com.kush.positions.domain.Outcome;
import com.kush.positions.domain.Side;
import com.kush.positions.domain.TradeInstruction;
import com.kush.positions.persistence.Position;
import com.kush.positions.persistence.PositionRepository;
import com.kush.positions.persistence.TradeRepository;
import com.kush.positions.persistence.TradeTransactionRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** Many threads hitting the same securities at once must not lose or double-count updates. */
@SpringBootTest
class ConcurrencyTest {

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

    @Test
    void concurrentTradesOnTheSameSecuritiesAreAllCounted() throws Exception {
        int tradesCount = 200;
        List<Callable<Outcome>> work = new ArrayList<>();
        for (int i = 1; i <= tradesCount; i++) {
            String security = i % 2 == 0 ? "HDFC" : "ICICI";
            TradeInstruction insert = new TradeInstruction(i, 1, security, 10, Action.INSERT, Side.BUY);
            // Every transaction is submitted twice, so duplicates race each other as well.
            work.add(() -> service.process(insert));
            work.add(() -> service.process(insert));
        }

        ExecutorService pool = Executors.newFixedThreadPool(16);
        try {
            List<Future<Outcome>> results = pool.invokeAll(work);
            Map<Outcome, Long> outcomes = new java.util.EnumMap<>(Outcome.class);
            for (Future<Outcome> result : results) {
                outcomes.merge(result.get(), 1L, Long::sum);
            }
            assertThat(outcomes).containsEntry(Outcome.APPLIED, (long) tradesCount)
                    .containsEntry(Outcome.DUPLICATE, (long) tradesCount);
        } finally {
            pool.shutdown();
        }

        Map<String, Long> net = service.positions().stream()
                .collect(Collectors.toMap(Position::getSecurityCode, Position::getQuantity));
        assertThat(net).isEqualTo(Map.of("HDFC", 1000L, "ICICI", 1000L));
        assertThat(transactions.count()).isEqualTo(tradesCount);
    }
}
