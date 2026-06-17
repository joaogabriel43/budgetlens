package com.budgetlens.application.exception;

public class BudgetLensException extends RuntimeException {

    public BudgetLensException(String message) {
        super(message);
    }

    public BudgetLensException(String message, Throwable cause) {
        super(message, cause);
    }
}
