
package com.finance.financialplanner;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface IncomeRepository extends JpaRepository<Income, Long> {

    List<Income> findAllByUser_IdOrderByDateDesc(Long userId);

    Optional<Income> findByIdAndUser_Id(Long id, Long userId);
}
