package com.duetkuuu.repository;

import com.duetkuuu.entity.EssentialFund;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EssentialFundRepository extends JpaRepository<EssentialFund, Long> {
    Optional<EssentialFund> findTopByOrderByIdAsc();
}
