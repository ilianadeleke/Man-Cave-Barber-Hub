CREATE TABLE barber_working_days (
                                     working_day_id UUID PRIMARY KEY,
                                     barber_id UUID NOT NULL,
                                     day_of_week INTEGER NOT NULL,
                                     start_time TIME NOT NULL,
                                     end_time TIME NOT NULL,
                                     break_start TIME,
                                     break_end TIME,

                                     CONSTRAINT uq_barber_working_day UNIQUE (barber_id, day_of_week),

                                     CONSTRAINT fk_working_day_barber
                                         FOREIGN KEY (barber_id) REFERENCES barbers(barber_id),

                                     CONSTRAINT valid_working_day_of_week
                                         CHECK (day_of_week BETWEEN 1 AND 7),

                                     CONSTRAINT valid_working_hours
                                         CHECK (end_time > start_time),

                                     CONSTRAINT valid_working_break
                                         CHECK (
                                             (break_start IS NULL AND break_end IS NULL)
                                                 OR (break_start IS NOT NULL AND break_end IS NOT NULL
                                                 AND break_end > break_start
                                                 AND break_start >= start_time
                                                 AND break_end <= end_time)
                                             )
);

CREATE TABLE barber_time_off (
                                 time_off_id UUID PRIMARY KEY,
                                 barber_id UUID NOT NULL,
                                 start_date DATE NOT NULL,
                                 end_date DATE NOT NULL,
                                 start_time TIME,
                                 end_time TIME,
                                 reason VARCHAR(255),

                                 CONSTRAINT fk_time_off_barber
                                     FOREIGN KEY (barber_id) REFERENCES barbers(barber_id),

                                 CONSTRAINT valid_time_off_dates
                                     CHECK (end_date >= start_date),

                                 CONSTRAINT valid_time_off_hours
                                     CHECK (
                                         (start_time IS NULL AND end_time IS NULL)
                                             OR (start_time IS NOT NULL AND end_time IS NOT NULL
                                             AND end_time > start_time
                                             AND start_date = end_date)
                                         )
);

CREATE INDEX idx_barber_time_off_barber_end ON barber_time_off (barber_id, end_date);