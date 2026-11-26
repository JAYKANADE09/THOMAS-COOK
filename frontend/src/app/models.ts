export interface RoomCategory {
  id: number; name: string; description: string; pricePerNight: number;
  totalRooms: number; maxGuests: number; availableRooms: number | null;
}
export interface Hotel {
  id: number; name: string; location: string; description: string;
  starRating: number; imageUrl: string | null; amenities: string[];
  roomCategories: RoomCategory[];
}
export interface Booking {
  id: number | null; reference: string | null; hotelId: number; roomCategoryId: number;
  roomCategoryName: string; guestName: string | null; guestEmail: string | null;
  checkIn: string; checkOut: string; nights: number; totalAmount: number;
  status: string | null; createdAt: string | null; availableRooms: number | null;
}
export interface FlexibleDateOption {
  checkIn: string; checkOut: string; nights: number; totalAmount: number;
  available: boolean; availableRooms: number; isRequestedDates: boolean; isCheapest: boolean;
}
export interface ApiError { timestamp: string; status: number; error: string; message: string; path: string; fieldErrors?: Record<string, string>; }
