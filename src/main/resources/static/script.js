
// =============================================
// SMART FINANCIAL LITERACY AND BUDGET PLANNER
// COMPLETE DASHBOARD JAVASCRIPT
// =============================================

// USER LOGIN CHECK
const userEmail = sessionStorage.getItem("userEmail");

if (
    sessionStorage.getItem("loggedIn") !== "true" ||
    !userEmail
) {
    window.location.replace("login.html");
}

// USER-SPECIFIC STORAGE
const STORAGE_KEY =
    "smartFinanceData_" +
    encodeURIComponent(userEmail.trim().toLowerCase());

const LEGACY_STORAGE_KEY = "smartFinanceData";

// DEFAULT DATA
function emptyData() {
    return {
        income: [],
        expenses: [],
        goals: [],
        budgets: {}
    };
}

// LOAD DATA
function loadData() {
    try {
        let savedData = localStorage.getItem(STORAGE_KEY);

        // Migrate old shared data if it exists
        if (!savedData) {
            savedData = localStorage.getItem(LEGACY_STORAGE_KEY);

            if (savedData) {
                localStorage.setItem(STORAGE_KEY, savedData);
                localStorage.removeItem(LEGACY_STORAGE_KEY);
            }
        }

        const saved = JSON.parse(savedData);

        if (saved && typeof saved === "object") {
            return {
                income: Array.isArray(saved.income) ? saved.income : [],
                expenses: Array.isArray(saved.expenses) ? saved.expenses : [],
                goals: Array.isArray(saved.goals) ? saved.goals : [],
                budgets:
                    saved.budgets &&
                    typeof saved.budgets === "object"
                        ? saved.budgets
                        : {}
            };
        }
    } catch (error) {
        console.error("Data loading error:", error);
    }

    return emptyData();
}

let data = loadData();

// SAVE DATA
function saveData() {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(data));
}

// HELPER FUNCTIONS
function money(amount) {
    return "₹" + Number(amount || 0).toLocaleString("en-IN", {
        maximumFractionDigits: 2
    });
}

function currentMonth() {
    return new Date().toISOString().slice(0, 7);
}

function getMonth(date) {
    return String(date || "").slice(0, 7);
}

function createElement(tag, text, className) {
    const element = document.createElement(tag);

    if (text !== undefined) {
        element.textContent = text;
    }

    if (className) {
        element.className = className;
    }

    return element;
}

function addDeleteButton(parent, callback) {
    const button = createElement("button", "Delete");
    button.type = "button";
    button.addEventListener("click", callback);
    parent.appendChild(button);
}

// =============================================
// NAVIGATION
// =============================================

function showSection(sectionId) {
    document.querySelectorAll(".page").forEach(section => {
        section.classList.remove("active");
    });

    const selected = document.getElementById(sectionId);

    if (selected) {
        selected.classList.add("active");
    }

    renderAll();
}

// =============================================
// INCOME MANAGEMENT
// =============================================

const incomeForm = document.getElementById("incomeForm");

incomeForm.addEventListener("submit", function(event) {
    event.preventDefault();

    const source = document.getElementById("incomeSource").value.trim();
    const amount = Number(document.getElementById("incomeAmount").value);
    const date = document.getElementById("incomeDate").value;

    if (!source || amount <= 0 || !date) {
        alert("Please enter valid income details.");
        return;
    }

    data.income.push({
        source: source,
        amount: amount,
        date: date
    });

    saveData();
    incomeForm.reset();

    alert("Income added successfully!");

    renderAll();
});

function renderIncome() {
    const list = document.getElementById("incomeList");
    list.innerHTML = "";

    if (data.income.length === 0) {
        list.textContent = "No income added yet.";
        return;
    }

    data.income.forEach((item, index) => {
        const row = createElement("div", undefined, "transaction-item");

        row.appendChild(
            createElement(
                "span",
                item.source + " | " + money(item.amount) + " | " + item.date
            )
        );

        addDeleteButton(row, function() {
            if (confirm("Delete this income record?")) {
                data.income.splice(index, 1);
                saveData();
                renderAll();
            }
        });

        list.appendChild(row);
    });
}

// =============================================
// EXPENSE MANAGEMENT
// =============================================

const expenseForm = document.getElementById("expenseForm");

expenseForm.addEventListener("submit", function(event) {
    event.preventDefault();

    const name = document.getElementById("expenseName").value.trim();
    const category = document.getElementById("expenseCategory").value;
    const amount = Number(document.getElementById("expenseAmount").value);
    const date = document.getElementById("expenseDate").value;

    if (!name || !category || amount <= 0 || !date) {
        alert("Please enter valid expense details.");
        return;
    }

    data.expenses.push({
        name: name,
        category: category,
        amount: amount,
        date: date
    });

    saveData();
    expenseForm.reset();

    alert("Expense added successfully!");

    renderAll();
});

function renderExpenses() {
    const list = document.getElementById("expenseList");
    list.innerHTML = "";

    if (data.expenses.length === 0) {
        list.textContent = "No expenses added yet.";
        return;
    }

    data.expenses.forEach((item, index) => {
        const row = createElement("div", undefined, "transaction-item");

        row.appendChild(
            createElement(
                "span",
                item.name + " | " +
                item.category + " | " +
                money(item.amount) + " | " +
                item.date
            )
        );

        addDeleteButton(row, function() {
            if (confirm("Delete this expense record?")) {
                data.expenses.splice(index, 1);
                saveData();
                renderAll();
            }
        });

        list.appendChild(row);
    });
}

// =============================================
// MONTHLY BUDGET PLANNER
// =============================================

const budgetForm = document.getElementById("budgetForm");

budgetForm.addEventListener("submit", function(event) {
    event.preventDefault();

    const amount = Number(document.getElementById("budgetAmount").value);

    if (amount <= 0) {
        alert("Please enter a valid budget.");
        return;
    }

    data.budgets[currentMonth()] = amount;

    saveData();
    budgetForm.reset();

    alert("Monthly budget saved successfully!");

    renderAll();
});

function renderBudget() {
    const month = currentMonth();
    const budget = Number(data.budgets[month] || 0);

    const monthlyExpenses = data.expenses
        .filter(item => getMonth(item.date) === month)
        .reduce((total, item) => total + Number(item.amount), 0);

    const display = document.getElementById("budgetDisplay");
    const progress = document.getElementById("budgetProgress");
    const message = document.getElementById("budgetMessage");

    display.textContent = money(budget);

    const percentage = budget > 0
        ? Math.min((monthlyExpenses / budget) * 100, 100)
        : 0;

    progress.style.width = percentage + "%";

    if (budget === 0) {
        message.textContent = "Set a monthly budget to begin.";
    } else if (monthlyExpenses > budget) {
        message.textContent =
            "Warning! You have exceeded your budget by " +
            money(monthlyExpenses - budget);
    } else {
        message.textContent =
            "You have used " + percentage.toFixed(1) +
            "% of your budget. Remaining: " +
            money(budget - monthlyExpenses);
    }
}

// =============================================
// SAVINGS GOALS
// =============================================

const savingsForm = document.getElementById("savingsForm");

savingsForm.addEventListener("submit", function(event) {
    event.preventDefault();

    const name = document.getElementById("goalName").value.trim();
    const target = Number(document.getElementById("goalTarget").value);
    const saved = Number(document.getElementById("goalSaved").value);

    if (!name || target <= 0 || saved < 0 || saved > target) {
        alert("Please enter valid savings goal details. Saved amount cannot exceed target.");
        return;
    }

    data.goals.push({
        name: name,
        target: target,
        saved: saved
    });

    saveData();
    savingsForm.reset();

    document.getElementById("goalSaved").value = 0;

    alert("Savings goal created successfully!");

    renderAll();
});

function renderSavings() {
    const list = document.getElementById("savingsList");
    list.innerHTML = "";

    if (data.goals.length === 0) {
        list.textContent = "No savings goals created yet.";
        return;
    }

    data.goals.forEach((goal, index) => {
        const container = createElement("div", undefined, "transaction-item");

        const percentage = Math.min(
            (Number(goal.saved) / Number(goal.target)) * 100,
            100
        );

        container.appendChild(
            createElement(
                "h3",
                goal.name
            )
        );

        container.appendChild(
            createElement(
                "p",
                "Target: " + money(goal.target)
            )
        );

        container.appendChild(
            createElement(
                "p",
                "Saved: " + money(goal.saved)
            )
        );

        container.appendChild(
            createElement(
                "p",
                "Progress: " + percentage.toFixed(1) + "%"
            )
        );

        const progress = createElement("div", undefined, "progress");
        const bar = createElement("div");

        bar.style.width = percentage + "%";
        progress.appendChild(bar);

        container.appendChild(progress);

        addDeleteButton(container, function() {
            if (confirm("Delete this savings goal?")) {
                data.goals.splice(index, 1);
                saveData();
                renderAll();
            }
        });

        list.appendChild(container);
    });
}

// =============================================
// DASHBOARD
// =============================================

function renderDashboard() {
    const totalIncome = data.income.reduce(
        (total, item) => total + Number(item.amount), 0
    );

    const totalExpense = data.expenses.reduce(
        (total, item) => total + Number(item.amount), 0
    );

    const balance = totalIncome - totalExpense;

    document.getElementById("totalIncome").textContent = money(totalIncome);

    document.getElementById("totalExpense").textContent = money(totalExpense);

    document.getElementById("balance").textContent = money(balance);

    const recent = document.getElementById("recentTransactions");
    recent.innerHTML = "";

    const transactions = [
        ...data.income.map(item => ({
            type: "Income",
            name: item.source,
            amount: Number(item.amount),
            date: item.date
        })),
        ...data.expenses.map(item => ({
            type: "Expense",
            name: item.name,
            amount: Number(item.amount),
            date: item.date
        }))
    ];

    transactions.sort((a, b) => b.date.localeCompare(a.date));

    if (transactions.length === 0) {
        recent.textContent = "No transactions yet.";
    } else {
        transactions.slice(0, 5).forEach(item => {
            const row = createElement(
                "p",
                item.date + " | " +
                item.type + " | " +
                item.name + " | " +
                money(item.amount)
            );

            recent.appendChild(row);
        });
    }
}

// =============================================
// MONTHLY REPORTS
// =============================================

const reportMonth = document.getElementById("reportMonth");

reportMonth.value = currentMonth();

reportMonth.addEventListener("change", renderReport);

function renderReport() {
    const selectedMonth = reportMonth.value;
    const result = document.getElementById("reportResult");

    const monthlyIncome = data.income
        .filter(item => getMonth(item.date) === selectedMonth)
        .reduce((total, item) => total + Number(item.amount), 0);

    const monthlyExpenses = data.expenses
        .filter(item => getMonth(item.date) === selectedMonth)
        .reduce((total, item) => total + Number(item.amount), 0);

    const savings = monthlyIncome - monthlyExpenses;

    result.innerHTML = "";

    result.appendChild(
        createElement("p", "Total Income: " + money(monthlyIncome))
    );

    result.appendChild(
        createElement("p", "Total Expenses: " + money(monthlyExpenses))
    );

    result.appendChild(
        createElement("p", "Remaining Balance: " + money(savings))
    );
}

// =============================================
// BACKEND CONNECTION STATUS
// =============================================

function checkBackend() {
    const status = document.getElementById("backendStatus");

    if (!status) return;

    fetch("/api/status")
        .then(response => {
            if (!response.ok) {
                throw new Error("Backend unavailable");
            }

            return response.text();
        })
        .then(message => {
            status.textContent = message;
        })
        .catch(error => {
            status.textContent = "Backend Disconnected";
            console.error(error);
        });
}

// =============================================
// RENDER EVERYTHING
// =============================================

function renderAll() {
    renderIncome();
    renderExpenses();
    renderBudget();
    renderSavings();
    renderDashboard();
    renderReport();
}

// INITIALIZE WEBSITE
renderAll();
checkBackend();

// Set today's date in income and expense forms
const today = new Date();
const todayString =
    today.getFullYear() + "-" +
    String(today.getMonth() + 1).padStart(2, "0") + "-" +
    String(today.getDate()).padStart(2, "0");

document.getElementById("incomeDate").value = todayString;
document.getElementById("expenseDate").value = todayString;
