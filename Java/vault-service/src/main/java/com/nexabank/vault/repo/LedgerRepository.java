package com.nexabank.vault.repo;

import com.nexabank.vault.model.LedgerRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LedgerRepository extends JpaRepository<LedgerRecord, Long> {

    List<LedgerRecord> findAllByOrderByIdDesc();

    List<LedgerRecord> findByCardHashOrderByIdDesc(String cardHash);
}
