package com.mancave.barberhub.appointments.dataaccesslayer.shophours;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class ShopHoursPersistenceTest {

    @MockBean private JwtDecoder jwtDecoder;

    @Autowired private ShopHoursRepository hours;
    @Autowired private ShopClosedDateRepository dates;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void migrationSeedsSevenOrderedWeekdaysWithoutExampleClosure() {
        assertThat(hours.findAllByOrderByDayOfWeekAsc())
                .extracting(ShopHours::getDayOfWeek)
                .containsExactly(1, 2, 3, 4, 5, 6, 7);
        ShopHours monday = hours.findById(1).orElseThrow();
        assertThat(monday.isClosed()).isFalse();
        assertThat(monday.getOpenTime()).isEqualTo(LocalTime.of(9, 0));
        assertThat(monday.getCloseTime()).isEqualTo(LocalTime.of(19, 0));
        ShopHours sunday = hours.findById(7).orElseThrow();
        assertThat(sunday.isClosed()).isTrue();
        assertThat(sunday.getOpenTime()).isNull();
        assertThat(sunday.getCloseTime()).isNull();
        assertThat(dates.findAll()).isEmpty();
    }

    @Test
    void updatedTimesPersist() {
        ShopHours monday = hours.findById(1).orElseThrow();
        monday.update(LocalTime.of(10, 30), LocalTime.of(18, 0), false);
        entityManager.flush();
        entityManager.clear();
        ShopHours saved = hours.findById(1).orElseThrow();
        assertThat(saved.getOpenTime()).isEqualTo(LocalTime.of(10, 30));
        assertThat(saved.getCloseTime()).isEqualTo(LocalTime.of(18, 0));
        assertThat(saved.isClosed()).isFalse();
    }

    @Test
    void closingDayClearsTimesAndReopeningRestoresThem() {
        ShopHours monday = hours.findById(1).orElseThrow();
        monday.update(LocalTime.of(9, 0), LocalTime.of(19, 0), true);
        entityManager.flush();
        entityManager.clear();
        ShopHours closed = hours.findById(1).orElseThrow();
        assertThat(closed.isClosed()).isTrue();
        assertThat(closed.getOpenTime()).isNull();
        assertThat(closed.getCloseTime()).isNull();
        closed.update(LocalTime.of(8, 0), LocalTime.of(16, 0), false);
        entityManager.flush();
        entityManager.clear();
        ShopHours reopened = hours.findById(1).orElseThrow();
        assertThat(reopened.isClosed()).isFalse();
        assertThat(reopened.getOpenTime()).isEqualTo(LocalTime.of(8, 0));
        assertThat(reopened.getCloseTime()).isEqualTo(LocalTime.of(16, 0));
    }

    @Test
    void closedDatesAreFilteredInclusivelyAndSorted() {
        LocalDate start = LocalDate.of(2099, 1, 1);
        dates.save(new ShopClosedDate(start.plusDays(2), "Later closure"));
        dates.save(new ShopClosedDate(start.minusDays(1), null));
        dates.save(new ShopClosedDate(start, "Holiday"));
        dates.flush();
        entityManager.clear();
        var upcoming = dates.findAllByClosedDateGreaterThanEqualOrderByClosedDateAsc(start);
        assertThat(upcoming).extracting(ShopClosedDate::getClosedDate)
                .containsExactly(start, start.plusDays(2));
        assertThat(upcoming.getFirst().getReason()).isEqualTo("Holiday");
    }

    @Test
    void closedDateCanBeRemoved() {
        LocalDate date = LocalDate.of(2099, 2, 1);
        dates.saveAndFlush(new ShopClosedDate(date, null));
        dates.deleteById(date);
        dates.flush();
        entityManager.clear();
        assertThat(dates.existsById(date)).isFalse();
    }

    @Test
    void databaseRejectsInvalidTimeRange() {
        assertThatThrownBy(() -> jdbc.update("""
                UPDATE appointments.shop_hours SET close_time = open_time WHERE day_of_week = 1
                """)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void databaseRejectsMissingTimesForOpenDay() {
        assertThatThrownBy(() -> jdbc.update("""
                UPDATE appointments.shop_hours SET open_time = NULL WHERE day_of_week = 1
                """)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void databaseRejectsDuplicateClosedDate() {
        LocalDate date = LocalDate.of(2099, 12, 25);
        jdbc.update("INSERT INTO appointments.shop_closed_dates (closed_date) VALUES (?)", date);
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO appointments.shop_closed_dates (closed_date) VALUES (?)
                """, date)).isInstanceOf(DataIntegrityViolationException.class);
    }
}
