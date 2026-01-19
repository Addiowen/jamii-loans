package com.owen.jamiiloans.repository;

import com.owen.jamiiloans.entity.LoanRepayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface LoanRepaymentRepository extends JpaRepository<LoanRepayment, Long> {
    List<LoanRepayment> findByLoanId(Long loanId);
    List<LoanRepayment> findByLoanIdOrderByPaymentDateDesc(Long loanId);

    @Query("SELECT r FROM LoanRepayment r WHERE r.paymentDate BETWEEN :startDate AND :endDate")
    List<LoanRepayment> findRepaymentsByDateRange(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    @Query("SELECT SUM(r.amount) FROM LoanRepayment r WHERE r.paymentDate BETWEEN :startDate AND :endDate")
    BigDecimal sumRepaymentsByDateRange(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );
}
