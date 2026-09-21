package io.github.George_Al3xander.cucumber.types;


import io.cucumber.java.ParameterType;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

public class CucumberParameterTypes {

    @ParameterType("\\d{2}/\\d{4}")
    public LocalDate monthYear(String value) {
        YearMonth yearMonth = YearMonth.parse(
                value,
                DateTimeFormatter.ofPattern("MM/yyyy")
        );

        return LocalDate.of(yearMonth.getYear(), yearMonth.getMonth().getValue(), 1);
    }
}
