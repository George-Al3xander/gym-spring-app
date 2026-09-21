package io.github.George_Al3xander.support;

import io.github.George_Al3xander.model.MonthWorkload;
import io.github.George_Al3xander.model.TrainerWorkload;
import io.github.George_Al3xander.model.YearWorkload;

public final class WorkloadUtils {
    public static YearWorkload findYearWorkload(
            TrainerWorkload workload,
            int year
    ) {
        return workload.getYears()
                .stream()
                .filter(y -> y.getYear() == year)
                .findFirst()
                .orElseThrow();
    }

    public static MonthWorkload findMonthWorkload(
            TrainerWorkload workload,
            int year,
            int month
    ) {
        return findMonthWorkload(
                findYearWorkload(workload, year),
                month
        );
    }

    public static MonthWorkload findMonthWorkload(
            YearWorkload year,
            int month
    ) {
        return year.getMonths()
                .stream()
                .filter(m -> m.getMonth() == month)
                .findFirst()
                .orElseThrow();
    }
}
