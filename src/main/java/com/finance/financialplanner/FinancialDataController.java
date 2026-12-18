
package com.finance.financialplanner;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/financial-data")
public class FinancialDataController {

    private final UserRepository userRepository;
    private final IncomeRepository incomeRepository;
    private final ExpenseRepository expenseRepository;
    private final SavingsGoalRepository savingsGoalRepository;
    private final BudgetRepository budgetRepository;

    public FinancialDataController(
            UserRepository userRepository,
            IncomeRepository incomeRepository,
            ExpenseRepository expenseRepository,
            SavingsGoalRepository savingsGoalRepository,
            BudgetRepository budgetRepository) {

        this.userRepository = userRepository;
        this.incomeRepository = incomeRepository;
        this.expenseRepository = expenseRepository;
        this.savingsGoalRepository = savingsGoalRepository;
        this.budgetRepository = budgetRepository;
    }

    // GET ALL FINANCIAL DATA FOR LOGGED-IN USER
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<?> getFinancialData(HttpSession session) {

        User user = getLoggedInUser(session);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please log in."));
        }

        Long userId = user.getId();

        List<Map<String, Object>> incomes = new ArrayList<>();

        for (Income item :
                incomeRepository.findAllByUser_IdOrderByDateDesc(userId)) {

            incomes.add(Map.of(
                    "id", item.getId(),
                    "source", item.getSource(),
                    "amount", item.getAmount(),
                    "date", item.getDate()
            ));
        }

        List<Map<String, Object>> expenses = new ArrayList<>();

        for (Expense item :
                expenseRepository.findAllByUser_IdOrderByDateDesc(userId)) {

            expenses.add(Map.of(
                    "id", item.getId(),
                    "name", item.getName(),
                    "category", item.getCategory(),
                    "amount", item.getAmount(),
                    "date", item.getDate()
            ));
        }

        List<Map<String, Object>> goals = new ArrayList<>();

        for (SavingsGoal item :
                savingsGoalRepository.findAllByUser_Id(userId)) {

            goals.add(Map.of(
                    "id", item.getId(),
                    "name", item.getName(),
                    "target", item.getTarget(),
                    "saved", item.getSaved()
            ));
        }

        Map<String, BigDecimal> budgets = new HashMap<>();

        for (Budget item : budgetRepository.findAllByUser_Id(userId)) {
            budgets.put(item.getMonth(), item.getAmount());
        }

        Map<String, Object> result = new HashMap<>();

        result.put("income", incomes);
        result.put("expenses", expenses);
        result.put("goals", goals);
        result.put("budgets", budgets);

        return ResponseEntity.ok(result);
    }

    // SAVE FINANCIAL DATA FOR LOGGED-IN USER
    @PutMapping
    @Transactional
    public ResponseEntity<?> saveFinancialData(
            @RequestBody DataRequest request,
            HttpSession session) {

        User user = getLoggedInUser(session);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please log in."));
        }

        if (request == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid financial data."));
        }

        List<Income> incomes = new ArrayList<>();
        List<Expense> expenses = new ArrayList<>();
        List<SavingsGoal> goals = new ArrayList<>();
        List<Budget> budgets = new ArrayList<>();

        try {

            // Prepare income records
            if (request.income != null) {
                for (IncomeItem item : request.income) {

                    if (item == null ||
                            item.source == null ||
                            item.source.isBlank() ||
                            item.date == null ||
                            item.date.isBlank() ||
                            item.amount == null ||
                            item.amount.compareTo(BigDecimal.ZERO) <= 0) {
                        return invalidData();
                    }

                    Income income = new Income();
                    income.setSource(item.source.trim());
                    income.setAmount(item.amount);
                    income.setDate(item.date);
                    income.setUser(user);

                    incomes.add(income);
                }
            }

            // Prepare expense records
            if (request.expenses != null) {
                for (ExpenseItem item : request.expenses) {

                    if (item == null ||
                            item.name == null ||
                            item.name.isBlank() ||
                            item.category == null ||
                            item.category.isBlank() ||
                            item.date == null ||
                            item.date.isBlank() ||
                            item.amount == null ||
                            item.amount.compareTo(BigDecimal.ZERO) <= 0) {
                        return invalidData();
                    }

                    Expense expense = new Expense();
                    expense.setName(item.name.trim());
                    expense.setCategory(item.category.trim());
                    expense.setAmount(item.amount);
                    expense.setDate(item.date);
                    expense.setUser(user);

                    expenses.add(expense);
                }
            }

            // Prepare savings goals
            if (request.goals != null) {
                for (GoalItem item : request.goals) {

                    if (item == null ||
                            item.name == null ||
                            item.name.isBlank() ||
                            item.target == null ||
                            item.saved == null ||
                            item.target.compareTo(BigDecimal.ZERO) <= 0 ||
                            item.saved.compareTo(BigDecimal.ZERO) < 0 ||
                            item.saved.compareTo(item.target) > 0) {
                        return invalidData();
                    }

                    SavingsGoal goal = new SavingsGoal();
                    goal.setName(item.name.trim());
                    goal.setTarget(item.target);
                    goal.setSaved(item.saved);
                    goal.setUser(user);

                    goals.add(goal);
                }
            }

            // Prepare monthly budgets
            if (request.budgets != null) {
                for (Map.Entry<String, BigDecimal> entry :
                        request.budgets.entrySet()) {

                    String month = entry.getKey();
                    BigDecimal amount = entry.getValue();

                    if (month == null ||
                            !month.matches("\\d{4}-\\d{2}") ||
                            amount == null ||
                            amount.compareTo(BigDecimal.ZERO) <= 0) {
                        return invalidData();
                    }

                    Budget budget = new Budget();
                    budget.setMonth(month);
                    budget.setAmount(amount);
                    budget.setUser(user);

                    budgets.add(budget);
                }
            }

        } catch (Exception error) {
            return invalidData();
        }

        // Replace only this user's records
        incomeRepository.deleteAll(
                incomeRepository.findAllByUser_IdOrderByDateDesc(user.getId())
        );

        expenseRepository.deleteAll(
                expenseRepository.findAllByUser_IdOrderByDateDesc(user.getId())
        );

        savingsGoalRepository.deleteAll(
                savingsGoalRepository.findAllByUser_Id(user.getId())
        );

        budgetRepository.deleteAll(
                budgetRepository.findAllByUser_Id(user.getId())
        );

        incomeRepository.saveAll(incomes);
        expenseRepository.saveAll(expenses);
        savingsGoalRepository.saveAll(goals);
        budgetRepository.saveAll(budgets);

        return ResponseEntity.ok(
                Map.of("message", "Financial data saved successfully.")
        );
    }

    private User getLoggedInUser(HttpSession session) {

        String email = (String) session.getAttribute("authenticatedEmail");

        if (email == null) {
            return null;
        }

        return userRepository.findByEmail(email).orElse(null);
    }

    private ResponseEntity<?> invalidData() {
        return ResponseEntity.badRequest()
                .body(Map.of("message", "Invalid financial data."));
    }

    // REQUEST DATA CLASSES

    public static class DataRequest {
        public List<IncomeItem> income;
        public List<ExpenseItem> expenses;
        public List<GoalItem> goals;
        public Map<String, BigDecimal> budgets;
    }

    public static class IncomeItem {
        public String source;
        public BigDecimal amount;
        public String date;
    }

    public static class ExpenseItem {
        public String name;
        public String category;
        public BigDecimal amount;
        public String date;
    }

    public static class GoalItem {
        public String name;
        public BigDecimal target;
        public BigDecimal saved;
    }
}
