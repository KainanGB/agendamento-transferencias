package com.tokiomarine.transfers.infrastructure;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tokiomarine.transfers.domain.Transfer;

public interface TransferRepository extends JpaRepository<Transfer, Long> {

    List<Transfer> findAllByOrderBySchedulingDateDescIdDesc();
}
