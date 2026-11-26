import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Booking } from '../models';

@Injectable({ providedIn: 'root' })
export class BookingService {
  private http = inject(HttpClient);
  private base = environment.apiBaseUrl;

  quote(categoryId: number, checkIn: string, checkOut: string): Observable<Booking> {
    return this.http.get<Booking>(
      `${this.base}/bookings/quote?roomCategoryId=${categoryId}&checkIn=${checkIn}&checkOut=${checkOut}`);
  }

  create(payload: { hotelId: number; roomCategoryId: number; guestName: string;
                    guestEmail: string; checkIn: string; checkOut: string }): Observable<Booking> {
    return this.http.post<Booking>(`${this.base}/bookings`, payload);
  }

  get(reference: string, email: string): Observable<Booking> {
    return this.http.get<Booking>(
      `${this.base}/bookings/${encodeURIComponent(reference)}?email=${encodeURIComponent(email)}`);
  }

  cancel(reference: string, email: string): Observable<Booking> {
    return this.http.post<Booking>(
      `${this.base}/bookings/${encodeURIComponent(reference)}/cancel?email=${encodeURIComponent(email)}`, {});
  }
}
