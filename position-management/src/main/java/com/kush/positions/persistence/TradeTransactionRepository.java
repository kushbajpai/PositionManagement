package com.kush.positions.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TradeTransactionRepository extends JpaRepository<TradeTransaction, Long> {

    boolean existsByTradeIdAndVersion(long tradeId, int version);

    List<TradeTransaction> findAllByOrderByIdAsc();
}
