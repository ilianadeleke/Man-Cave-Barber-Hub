export interface BarberResponseDTO {
  barberId: string;
  firstName: string;
  lastName: string;
  email: string;
  phoneNumber: string;
  barberPercentage: number;
  shopPercentage: number;
  barberStatus: 'ACTIVE' | 'INACTIVE';
  bio: string | null;
  profilePhotoUrl: string | null;
  serviceIds: string[];
  invitationRequested?: boolean | null;
}
