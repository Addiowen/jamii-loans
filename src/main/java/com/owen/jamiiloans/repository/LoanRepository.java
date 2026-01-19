package com.owen.jamiiloans.repository;

import com.owen.jamiiloans.entity.Loan;
import com.owen.jamiiloans.entity.LoanStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface LoanRepository extends JpaRepository<Loan, Long> {
    Optional<Loan> findByLoanNumber(String loanNumber);
    List<Loan> findByCustomerId(Long customerId);
    List<Loan> findByStatus(LoanStatus status);
    List<Loan> findByCustomerIdAndStatus(Long customerId, LoanStatus status);

    @Query("SELECT l FROM Loan l WHERE l.status = :status AND l.dueDate < :date")
    List<Loan> findOverdueLoans(@Param("status") LoanStatus status, @Param("date") LocalDateTime date);

    @Query("SELECT l FROM Loan l WHERE l.status IN :statuses AND l.createdAt BETWEEN :startDate AND :endDate")
    List<Loan> findLoansByStatusAndDateRange(
            @Param("statuses") List<LoanStatus> statuses,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    @Query("SELECT COUNT(l) FROM Loan l WHERE l.status = :status")
    Long countByStatus(@Param("status") LoanStatus status);

    @Query("SELECT SUM(l.principalAmount) FROM Loan l WHERE l.status = :status")
    BigDecimal sumPrincipalByStatus(@Param("status") LoanStatus status);

    @Query("SELECT SUM(l.outstandingBalance) FROM Loan l WHERE l.status IN :statuses")
    BigDecimal sumOutstandingBalanceByStatuses(@Param("statuses") List<LoanStatus> statuses);
}
