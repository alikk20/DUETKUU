package com.duetkuuu;

import com.duetkuuu.entity.*;
import com.duetkuuu.entity.enums.*;
import com.duetkuuu.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class Stage1PersistenceTest {

    @Autowired private AppSettingsRepository appSettingsRepository;
    @Autowired private InitialBalanceRepository initialBalanceRepository;
    @Autowired private CashDenominationRepository cashDenominationRepository;
    @Autowired private TransactionRepository transactionRepository;
    @Autowired private SavingsGoalRepository savingsGoalRepository;
    @Autowired private SavingsGoalTransactionRepository savingsGoalTransactionRepository;
    @Autowired private WishlistRepository wishlistRepository;
    @Autowired private EssentialFundRepository essentialFundRepository;
    @Autowired private EssentialFundTransactionRepository essentialFundTransactionRepository;

    @Test
    void contextLoadsAndStartupDefaultsExist() {
        assertThat(appSettingsRepository.findTopByOrderByIdAsc()).isPresent();
        assertThat(essentialFundRepository.findTopByOrderByIdAsc()).isPresent();
        EssentialFund fund = essentialFundRepository.findTopByOrderByIdAsc().orElseThrow();
        assertThat(fund.getTargetAmount()).isEqualByComparingTo("150000.00");
    }

    @Test
    void allRepositoriesPersistAndQueryCorrectly() {
        InitialBalance balance = new InitialBalance();
        balance.setInitialCash(new BigDecimal("300000.00"));
        balance.setInitialSaldo(new BigDecimal("4700000.00"));
        balance.setCurrentCash(new BigDecimal("300000.00"));
        balance.setCurrentSaldo(new BigDecimal("4700000.00"));

        CashDenomination denom = new CashDenomination();
        denom.setInitialBalance(balance);
        denom.setDenomination(100000);
        denom.setQuantity(3);
        denom.recalculateSubtotal();
        balance.getDenominations().add(denom);
        initialBalanceRepository.save(balance);

        assertThat(cashDenominationRepository.findByInitialBalanceIdOrderByDenominationDesc(balance.getId()))
                .hasSize(1)
                .first()
                .satisfies(d -> assertThat(d.getSubtotal()).isEqualByComparingTo("300000.00"));

        Transaction tx = new Transaction();
        tx.setTransactionDate(LocalDateTime.now());
        tx.setType(TransactionType.INCOME);
        tx.setCategory("SHOPEEFOOD");
        tx.setAmount(new BigDecimal("120000.00"));
        tx.setSourceFund(FundSource.SPLIT);
        tx.setCashAmount(new BigDecimal("70000.00"));
        tx.setSaldoAmount(new BigDecimal("50000.00"));
        tx.setDescription("Orderan pagi");
        transactionRepository.save(tx);

        assertThat(transactionRepository.findTop10ByOrderByTransactionDateDescIdDesc()).hasSize(1);

        SavingsGoal goal = new SavingsGoal();
        goal.setName("Dana Darurat");
        goal.setTargetAmount(new BigDecimal("3000000.00"));
        goal.setCollectedAmount(new BigDecimal("1500000.00"));
        savingsGoalRepository.save(goal);

        SavingsGoalTransaction sgt = new SavingsGoalTransaction();
        sgt.setSavingsGoal(goal);
        sgt.setTransaction(tx);
        sgt.setType(GoalTransactionType.ADD);
        sgt.setMethod(AllocationMethod.AUTOMATIC);
        sgt.setAmount(new BigDecimal("50000.00"));
        savingsGoalTransactionRepository.save(sgt);

        assertThat(savingsGoalTransactionRepository.findBySavingsGoalIdOrderByTransactionDateDescIdDesc(goal.getId()))
                .hasSize(1);

        WishlistItem item = new WishlistItem();
        item.setItemName("iPhone 13");
        item.setPrice(new BigDecimal("8500000.00"));
        wishlistRepository.save(item);

        assertThat(wishlistRepository.findTopByStatusOrderByAddedDateDesc(WishlistStatus.NOT_PURCHASED))
                .isPresent();

        EssentialFund fund = essentialFundRepository.findTopByOrderByIdAsc().orElseThrow();
        EssentialFundTransaction eft = new EssentialFundTransaction();
        eft.setEssentialFund(fund);
        eft.setType(EssentialTransactionType.ALLOCATE);
        eft.setSourceFund(FundSource.CASH);
        eft.setCategory(EssentialCategory.PENYISIHAN);
        eft.setAmount(new BigDecimal("10000.00"));
        essentialFundTransactionRepository.save(eft);

        assertThat(essentialFundTransactionRepository.findByEssentialFundIdOrderByTransactionDateDescIdDesc(fund.getId()))
                .hasSize(1);
    }
}
