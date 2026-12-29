package com.duetkuuu.service;

import com.duetkuuu.entity.SavingsGoal;
import com.duetkuuu.entity.SavingsGoalTransaction;
import com.duetkuuu.entity.enums.AllocationMethod;
import com.duetkuuu.entity.enums.GoalTransactionType;
import com.duetkuuu.repository.SavingsGoalRepository;
import com.duetkuuu.repository.SavingsGoalTransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class SavingsGoalService {

    private final SavingsGoalRepository savingsGoalRepository;
    private final SavingsGoalTransactionRepository savingsGoalTransactionRepository;

    public SavingsGoalService(SavingsGoalRepository savingsGoalRepository,
                              SavingsGoalTransactionRepository savingsGoalTransactionRepository) {
        this.savingsGoalRepository = savingsGoalRepository;
        this.savingsGoalTransactionRepository = savingsGoalTransactionRepository;
    }

    @Transactional(readOnly = true)
    public List<SavingsGoal> findAll() {
        return savingsGoalRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<SavingsGoalTransaction> findRecentHistory() {
        return savingsGoalTransactionRepository.findTop20ByOrderByTransactionDateDescIdDesc();
    }

    @Transactional
    public SavingsGoal createGoal(String name, BigDecimal targetAmount, BigDecimal collectedAmount, String notes) {
        validateTargetAmount(targetAmount);
        BigDecimal initialCollected = collectedAmount != null ? collectedAmount : BigDecimal.ZERO;
        if (initialCollected.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Jumlah terkumpul tidak boleh negatif.");
        }

        SavingsGoal goal = new SavingsGoal();
        goal.setName(name.trim());
        goal.setTargetAmount(targetAmount);
        goal.setCollectedAmount(initialCollected);
        goal.setNotes(notes);
        goal = savingsGoalRepository.save(goal);

        if (initialCollected.compareTo(BigDecimal.ZERO) > 0) {
            recordAllocationHistory(goal, GoalTransactionType.ADD, AllocationMethod.MANUAL,
                    initialCollected, "Saldo awal target");
        }
        return goal;
    }

    @Transactional
    public SavingsGoal updateGoal(Long id, String name, BigDecimal targetAmount, String notes) {
        validateTargetAmount(targetAmount);
        SavingsGoal goal = savingsGoalRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Target tidak ditemukan."));
        goal.setName(name.trim());
        goal.setTargetAmount(targetAmount);
        goal.setNotes(notes);
        return savingsGoalRepository.save(goal);
    }

    @Transactional
    public void deleteGoal(Long id) {
        savingsGoalRepository.deleteById(id);
    }

    /**
     * Virtual allocation to a savings goal. Does NOT modify Cash, Saldo, or Total Assets.
     */
    @Transactional
    public void adjustAllocation(Long goalId, GoalTransactionType type, AllocationMethod method,
                                 BigDecimal amount, String notes) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Nominal alokasi harus lebih dari nol.");
        }
        SavingsGoal goal = savingsGoalRepository.findById(goalId)
                .orElseThrow(() -> new IllegalArgumentException("Target tidak ditemukan."));

        if (type == GoalTransactionType.ADD) {
            goal.setCollectedAmount(goal.getCollectedAmount().add(amount));
        } else {
            if (goal.getCollectedAmount().compareTo(amount) < 0) {
                throw new IllegalArgumentException("Pengurangan melebihi dana terkumpul pada target ini.");
            }
            goal.setCollectedAmount(goal.getCollectedAmount().subtract(amount));
        }

        savingsGoalRepository.save(goal);
        recordAllocationHistory(goal, type, method, amount, notes);
    }

    private void recordAllocationHistory(SavingsGoal goal, GoalTransactionType type,
                                         AllocationMethod method, BigDecimal amount, String notes) {
        SavingsGoalTransaction sgt = new SavingsGoalTransaction();
        sgt.setSavingsGoal(goal);
        sgt.setType(type);
        sgt.setMethod(method != null ? method : AllocationMethod.MANUAL);
        sgt.setAmount(amount);
        sgt.setNotes(notes);
        sgt.setTransactionDate(LocalDateTime.now());
        savingsGoalTransactionRepository.save(sgt);
    }

    private void validateTargetAmount(BigDecimal targetAmount) {
        if (targetAmount == null || targetAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Nominal target harus lebih dari nol.");
        }
    }
}
