package com.mancave.barberhub.appointments.businesslayer.shophours;

import com.mancave.barberhub.appointments.dataaccesslayer.shophours.*;
import com.mancave.barberhub.appointments.presentationlayer.shophours.ShopHoursDTO.*;
import com.mancave.barberhub.appointments.utils.exceptions.ConflictException;
import com.mancave.barberhub.appointments.utils.exceptions.NotFoundException;
import com.mancave.barberhub.appointments.utils.exceptions.ShopHoursValidationException;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;

@Service
@RequiredArgsConstructor
public class ShopHoursService {
    private static final ZoneId SHOP_ZONE = ZoneId.of("America/Toronto");
    private final ShopHoursRepository hours;
    private final ShopClosedDateRepository dates;
    private final EntityManager entityManager;

    @Transactional(readOnly = true)
    public Schedule get() {
        return readSchedule();
    }

    @Transactional
    public Schedule update(Update request) {
        if (request == null || request.weeklyHours() == null || request.weeklyHours().size() != 7) {
            throw new ShopHoursValidationException("error.shopHours.week");
        }
        var seen = new HashSet<Integer>();
        for (Day day : request.weeklyHours()) {
            if (day == null || day.dayOfWeek() == null || day.dayOfWeek() < 1 || day.dayOfWeek() > 7
                    || !seen.add(day.dayOfWeek()) || day.closed() == null) {
                throw new ShopHoursValidationException("error.shopHours.week");
            }
            if (!day.closed() && (day.openTime() == null || day.closeTime() == null
                    || !day.closeTime().isAfter(day.openTime()))) {
                throw new ShopHoursValidationException("error.shopHours.times");
            }
        }
        // Validate the entire request before making any changes.
        for (Day day : request.weeklyHours()) {
            ShopHours row = hours.findById(day.dayOfWeek()).orElseThrow();
            row.update(day.openTime(), day.closeTime(), day.closed());
        }
        hours.flush();
        return readSchedule();
    }

    @Transactional
    public ClosedDate addClosedDate(ClosedDate request) {
        if (request == null || request.closedDate() == null || request.closedDate().isBefore(today())) {
            throw new ShopHoursValidationException("error.shopHours.date");
        }
        String reason = request.reason() == null ? null : request.reason().strip();
        if (reason != null && reason.length() > 255) {
            throw new ShopHoursValidationException("error.shopHours.reason");
        }
        if (dates.existsById(request.closedDate())) {
            throw new ConflictException("error.shopHours.duplicateDate");
        }
        // Insert rather than merge: the primary key also prevents concurrent duplicate inserts.
        ShopClosedDate row = new ShopClosedDate(request.closedDate(), reason);
        entityManager.persist(row);
        entityManager.flush();
        return toDate(row);
    }

    @Transactional
    public void removeClosedDate(LocalDate date) {
        ShopClosedDate row = dates.findById(date)
                .orElseThrow(() -> new NotFoundException("error.shopHours.missingDate"));
        dates.delete(row);
    }

    private Schedule readSchedule() {
        return new Schedule(hours.findAllByOrderByDayOfWeekAsc().stream()
                .map(row -> new Day(row.getDayOfWeek(), row.getOpenTime(), row.getCloseTime(), row.isClosed()))
                .toList(), dates.findAllByClosedDateGreaterThanEqualOrderByClosedDateAsc(today()).stream()
                .map(ShopHoursService::toDate).toList());
    }

    private static ClosedDate toDate(ShopClosedDate row) {
        return new ClosedDate(row.getClosedDate(), row.getReason());
    }

    private static LocalDate today() {
        return LocalDate.now(SHOP_ZONE);
    }
}
