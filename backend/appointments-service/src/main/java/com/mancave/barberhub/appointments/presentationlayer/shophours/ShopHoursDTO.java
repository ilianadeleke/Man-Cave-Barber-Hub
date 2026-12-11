package com.mancave.barberhub.appointments.presentationlayer.shophours;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class ShopHoursDTO {
    private ShopHoursDTO() {}

    public record Day(Integer dayOfWeek, LocalTime openTime, LocalTime closeTime, Boolean closed) {}
    public record ClosedDate(LocalDate closedDate, String reason) {}
    public record Update(List<Day> weeklyHours) {}
    public record Schedule(List<Day> weeklyHours, List<ClosedDate> closedDates) {}
}
