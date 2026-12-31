// CUST-06: what GET /api/v1/appointments/mine returns. Dates and times are the shop's local time.
export type AppointmentStatus = 'BOOKED' | 'CANCELLED';

export interface CustomerAppointment {
  appointmentId: string;
  serviceName: string;
  barberId: string;
  barberName: string;
  date: string; // 2027-01-05
  startTime: string; // 14:00
  endTime: string;
  durationMinutes: number;
  price: number; // before tax
  status: AppointmentStatus;
  cancellable: boolean;
  cancelDeadline: string; // 2027-01-04T14:00
}

export interface MyAppointments {
  cancellationNoticeHours: number;
  upcoming: CustomerAppointment[]; // soonest first
  history: CustomerAppointment[]; // past or cancelled, newest first
}
