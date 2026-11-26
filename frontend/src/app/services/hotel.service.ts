import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { FlexibleDateOption, Hotel } from '../models';

/** All calls use the relative base from environment.ts - no hardcoded
 *  host or port anywhere. Dev proxy and prod Nginx both serve /api. */
@Injectable({ providedIn: 'root' })
export class HotelService {
  private http = inject(HttpClient);
  private base = environment.apiBaseUrl;

  search(location?: string): Observable<Hotel[]> {
    const q = location ? `?location=${encodeURIComponent(location)}` : '';
    return this.http.get<Hotel[]>(`${this.base}/hotels${q}`);
  }

  getHotel(id: number, checkIn?: string, checkOut?: string): Observable<Hotel> {
    const q = checkIn && checkOut ? `?checkIn=${checkIn}&checkOut=${checkOut}` : '';
    return this.http.get<Hotel>(`${this.base}/hotels/${id}${q}`);
  }

  flexibleDates(hotelId: number, categoryId: number, checkIn: string, checkOut: string)
      : Observable<FlexibleDateOption[]> {
    return this.http.get<FlexibleDateOption[]>(
      `${this.base}/hotels/${hotelId}/flexible-dates?roomCategoryId=${categoryId}&checkIn=${checkIn}&checkOut=${checkOut}`);
  }
}
