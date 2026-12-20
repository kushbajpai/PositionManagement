package com.kush.positions.persistence;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PositionRepository extends JpaRepository<Position, String> {

    List<Position> findAllByOrderBySecurityCodeAsc();

    /** Row lock (SELECT ... FOR UPDATE): hot securities queue up instead of failing and retrying. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Position p where p.securityCode = :securityCode")
    Optional<Position> findForUpdate(String securityCode);
}
