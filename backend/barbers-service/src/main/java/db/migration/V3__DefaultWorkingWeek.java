package db.migration;

import com.mancave.barberhub.barbers.businesslayer.availability.DefaultWorkingWeek;
import com.mancave.barberhub.barbers.dataaccesslayer.availability.WorkingDay;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Barbers created before new barbers got a default week have no hours, so nobody can book them.
// Give each of them the shop's usual week. Barbers who already set their hours are left alone.
// Written in Java because H2 (tests) and Postgres don't share a function to make a UUID.
public class V3__DefaultWorkingWeek extends BaseJavaMigration {

    private static final String BARBERS_WITHOUT_HOURS = "SELECT b.barber_id FROM barbers b WHERE NOT EXISTS"
            + " (SELECT 1 FROM barber_working_days w WHERE w.barber_id = b.barber_id)";

    private static final String INSERT_DAY = "INSERT INTO barber_working_days"
            + " (working_day_id, barber_id, day_of_week, start_time, end_time) VALUES (?, ?, ?, ?, ?)";

    @Override
    public void migrate(Context context) throws Exception {
        Connection connection = context.getConnection();
        List<UUID> barberIds = new ArrayList<>();
        try (PreparedStatement select = connection.prepareStatement(BARBERS_WITHOUT_HOURS);
             ResultSet rows = select.executeQuery()) {
            while (rows.next()) {
                barberIds.add(rows.getObject(1, UUID.class));
            }
        }

        try (PreparedStatement insert = connection.prepareStatement(INSERT_DAY)) {
            for (UUID barberId : barberIds) {
                for (WorkingDay day : DefaultWorkingWeek.forBarber(barberId)) {
                    insert.setObject(1, day.getWorkingDayId());
                    insert.setObject(2, barberId);
                    insert.setInt(3, day.getDayOfWeek());
                    insert.setTime(4, Time.valueOf(day.getStartTime()));
                    insert.setTime(5, Time.valueOf(day.getEndTime()));
                    insert.addBatch();
                }
            }
            insert.executeBatch();
        }
    }
}
