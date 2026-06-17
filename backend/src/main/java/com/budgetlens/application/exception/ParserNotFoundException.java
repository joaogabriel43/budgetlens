package com.budgetlens.application.exception;

public class ParserNotFoundException extends BudgetLensException {

    public ParserNotFoundException(String fileName) {
        super("Nenhum parser compatível encontrado para o arquivo: " + fileName);
    }
}
