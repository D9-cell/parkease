export interface ApiEnvelope<T> {
  success: boolean;
  data: T;
  error: {
    code: string;
    message: string;
  } | null;
}

export type Role = 'DRIVER' | 'HOST' | 'ADMIN';
export type VehicleType = 'TWO_WHEELER' | 'FOUR_WHEELER' | 'SUV' | 'COMMERCIAL';
export type Amenity = 'COVERED' | 'CCTV' | 'EV_CHARGING' | 'SECURITY_GUARD' | 'GATED' | 'FAST_EXIT' | 'WASHROOM' | 'SHADE';
export type BookingStatus = 'INITIATED' | 'PENDING_PAYMENT' | 'CONFIRMED' | 'ACTIVE' | 'COMPLETED' | 'CANCELLED' | 'TIMED_OUT' | 'OVERSTAY';

export interface City {
  id: string;
  name: string;
  state: string;
  latitude: number;
  longitude: number;
}

export interface SubArea {
  id: string;
  cityId: string;
  name: string;
  latitude: number;
  longitude: number;
}

export interface UserProfile {
  id: string;
  fullName: string;
  phone: string;
  cityId: string;
  roles: Role[];
  rating: number;
  verified: boolean;
  walletBalance: number;
  avatarColor: string;
}

export interface Vehicle {
  id: string;
  ownerId: string;
  registrationNumber: string;
  type: VehicleType;
  model: string;
  color: string;
}

export interface ParkingSpot {
  id: string;
  ownerId: string;
  cityId: string;
  subAreaId: string;
  title: string;
  description: string;
  address: string;
  latitude: number;
  longitude: number;
  supportedVehicles: VehicleType[];
  amenities: Amenity[];
  pricePerHour: number;
  rating: number;
  reviewCount: number;
  active: boolean;
  instantBook: boolean;
  verified: boolean;
  accessType: string;
}

export interface SearchResult {
  spotId: string;
  title: string;
  address: string;
  cityName: string;
  subAreaName: string;
  pricePerHour: number;
  estimatedTotal: number;
  distanceKm: number;
  rating: number;
  reviewCount: number;
  amenities: Amenity[];
  vehicleTypes: VehicleType[];
  available: boolean;
  verified: boolean;
  instantBook: boolean;
  latitude: number;
  longitude: number;
  accessType: string;
  hostName: string;
}

export interface AvailabilityWindow {
  dayOfWeek: string;
  openTime: string;
  closeTime: string;
}

export interface BlockedSlot {
  startTime: string;
  endTime: string;
  status: BookingStatus;
}

export interface SpotDetails {
  spot: ParkingSpot;
  city: City;
  subArea: SubArea;
  host: UserProfile;
  weeklyWindows: AvailabilityWindow[];
  upcomingBlockedSlots: BlockedSlot[];
  highlights: string[];
}

export interface SpotAvailability {
  spotId: string;
  requestedStart: string;
  requestedEnd: string;
  available: boolean;
  weeklyWindows: AvailabilityWindow[];
  blockedSlots: BlockedSlot[];
}

export interface BookingView {
  bookingId: string;
  spotId: string;
  spotTitle: string;
  cityName: string;
  subAreaName: string;
  hostName: string;
  driverName: string;
  vehicleNumber: string;
  vehicleType: VehicleType;
  status: BookingStatus;
  startTime: string;
  endTime: string;
  lockedPrice: number;
  qrToken: string;
  pin: string;
  paymentReference: string;
  note: string | null;
  cancellable: boolean;
  canCheckIn: boolean;
  canCheckOut: boolean;
}

export interface AuthSession {
  token: string;
  user: UserProfile;
  vehicles: Vehicle[];
}

export interface SeedSummary {
  cityCount: number;
  subAreaCount: number;
  userCount: number;
  vehicleCount: number;
  spotCount: number;
  bookingCount: number;
}

export interface BootstrapSnapshot {
  cities: City[];
  subAreas: SubArea[];
  demoUsers: UserProfile[];
  featuredSpots: SearchResult[];
  seedSummary: SeedSummary;
}

export interface HostMetrics {
  activeSpots: number;
  totalBookings: number;
  monthlyRevenue: number;
  utilizationPercent: number;
  averageRating: number;
  ownedSpots: ParkingSpot[];
  recentBookings: BookingView[];
}

export interface ChatReply {
  sessionId: string;
  reply: string;
  suggestedSpots: SearchResult[];
  booking: BookingView | null;
  quickReplies: string[];
}
