package kiss.csanad.hackaton.dto;

public record VacationBalanceDto(
        int totalEntitlement,
        int usedDays,
        int pendingDays,
        int remainingDays,
        int sickDaysUsed
) {
}