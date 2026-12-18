
package com.finance.financialplanner;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    List<Budget> findAllByUser_Id(Long userId);

    Optional<Budget> findByMonthAndUser_Id(String month, Long userId);
}
