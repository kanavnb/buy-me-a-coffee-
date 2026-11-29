package kg.coffee.dto;

import java.math.BigDecimal;

public record DashboardStats(BigDecimal totalEarned, BigDecimal thisMonth, long supporters, long coffees,
                             Integer goalPercent) {
}
