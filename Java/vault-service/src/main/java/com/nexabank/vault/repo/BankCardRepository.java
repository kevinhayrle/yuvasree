package com.nexabank.vault.repo;

import com.nexabank.vault.model.BankCard;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BankCardRepository extends JpaRepository<BankCard, Long> {

    Optional<BankCard> findByCardNumberHash(String cardNumberHash);

    /** Locks the row so two simultaneous withdrawals cannot both spend the same money. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from BankCard c where c.cardNumberHash = :hash")
    Optional<BankCard> findByHashForUpdate(@Param("hash") String hash);
}
