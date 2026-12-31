package com.mancave.barberhub.barbers.dataaccesslayer.availability;

import db.migration.V3__DefaultWorkingWeek;
import javax.sql.DataSource;
import org.flywaydb.core.api.migration.Context;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceUtils;

import java.sql.Connection;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// V3 runs once at startup, before any barber exists. Here we add barbers first and run it again.
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class DefaultWorkingWeekMigrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private DataSource dataSource;

    @Test
    void barbersWithoutHoursGetTheShopsWeek_barbersWithHoursAreLeftAlone() throws Exception {
        UUID withoutHours = insertBarber("no.hours@example.com");
        UUID withHours = insertBarber("has.hours@example.com");
        jdbc.update("INSERT INTO barber_working_days (working_day_id, barber_id, day_of_week, start_time, end_time)"
                + " VALUES (?, ?, 2, TIME '10:00:00', TIME '14:00:00')", UUID.randomUUID(), withHours);

        // The test's own connection, so the migration sees the barbers added above.
        Connection connection = DataSourceUtils.getConnection(dataSource);
        Context context = mock(Context.class);
        when(context.getConnection()).thenReturn(connection);
        new V3__DefaultWorkingWeek().migrate(context);

        assertThat(jdbc.queryForList(
                "SELECT day_of_week FROM barber_working_days WHERE barber_id = ? ORDER BY day_of_week",
                Integer.class, withoutHours)).containsExactly(1, 2, 3, 4, 5, 6);
        assertThat(jdbc.queryForObject(
                "SELECT CAST(end_time AS VARCHAR) FROM barber_working_days WHERE barber_id = ? AND day_of_week = 6",
                String.class, withoutHours)).startsWith("17:00");
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM barber_working_days WHERE barber_id = ?", Integer.class, withHours))
                .isEqualTo(1);
    }

    private UUID insertBarber(String email) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO barbers (barber_id, first_name, last_name, email, phone_number,"
                + " barber_percentage, shop_percentage, barber_status) VALUES (?, 'Test', 'Barber', ?, '5145550000',"
                + " 60, 40, 'ACTIVE')", id, email);
        return id;
    }
}
