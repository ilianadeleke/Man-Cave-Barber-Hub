export interface EmployeeFormDTO {
  firstName: string;
  lastName: string;
  email: string;
  phoneNumber: string;
  role: 'BARBER';
  barberPercentage: number;
  shopPercentage: number;
  barberStatus: 'ACTIVE' | 'INACTIVE';
  bio: string | null;
  profilePhotoUrl: string | null;
  serviceIds: string[];
}
