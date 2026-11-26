import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { HotelService } from '../../services/hotel.service';
import { ApiError, FlexibleDateOption, Hotel } from '../../models';

@Component({
  selector: 'app-hotel-detail',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    @if (error) { <div class="error">{{ error }}</div> }
    @if (hotel) {
      <a routerLink="/">← Back to hotels</a>
      <div class="card">
        <h2>{{ hotel.name }} <span class="muted">{{ '★'.repeat(hotel.starRating) }}</span></h2>
        <p class="muted">{{ hotel.location }}</p>
        <p>{{ hotel.description }}</p>
        <p>@for (a of hotel.amenities; track a) { <span class="badge">{{ a }}</span> } </p>
      </div>
      <div class="card">
        <h3>Check availability</h3>
        <div class="row">
          <div><label for="in">Check-in</label><input id="in" type="date" [(ngModel)]="checkIn"></div>
          <div><label for="out">Check-out</label><input id="out" type="date" [(ngModel)]="checkOut"></div>
          <div><button style="margin-top: 32px" (click)="load()" [disabled]="!checkIn || !checkOut">Check</button></div>
        </div>
        @if (dateError) { <div class="error">{{ dateError }}</div> }
      </div>
      @for (cat of hotel.roomCategories; track cat.id) {
        <div class="card">
          <h3>{{ cat.name }} - <span class="price">₹{{ cat.pricePerNight }}</span> / night</h3>
          <p class="muted">{{ cat.description }} · Sleeps {{ cat.maxGuests }} · {{ cat.totalRooms }} rooms in total</p>
          @if (cat.availableRooms !== null && cat.availableRooms !== undefined) {
            <p>
              @if (cat.availableRooms > 0) {
                <span class="badge">{{ cat.availableRooms }} room(s) left for these dates</span>
              } @else {
                <span class="badge" style="background:#fdecea;color:#8f1d16">Sold out for these dates</span>
              }
            </p>
            <div class="row">
              <div>
                <a [routerLink]="['/book', hotel.id, cat.id]"
                   [queryParams]="{checkIn: checkIn, checkOut: checkOut}">
                  <button [disabled]="cat.availableRooms === 0">Book this room</button>
                </a>
              </div>
              <div><button class="secondary" (click)="showFlexible(cat.id)">Flexible dates - cheapest stay</button></div>
            </div>
          } @else {
            <p class="muted">Choose dates above to see live availability for this room.</p>
          }
        </div>
      }
      @if (flexible.length > 0) {
        <div class="card">
          <h3>Flexible dates - same {{ flexible[0].nights }}-night stay, shifted ±3 days</h3>
          <table>
            <tr><th>Check-in</th><th>Check-out</th><th>Total</th><th></th></tr>
            @for (o of flexible; track o.checkIn) {
              <tr>
                <td>{{ o.checkIn }}</td><td>{{ o.checkOut }}</td>
                <td>₹{{ o.totalAmount }}</td>
                <td>
                  @if (o.isCheapest) { <span class="badge">Cheapest</span> }
                  @if (o.isRequestedDates) { <span class="badge">Your dates</span> }
                  @if (!o.available) { <span class="muted">Sold out</span> }
                </td>
              </tr>
            }
          </table>
        </div>
      }
    }
  `
})
export class HotelDetailComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private hotelsApi = inject(HotelService);
  hotel: Hotel | null = null;
  checkIn = '';
  checkOut = '';
  dateError = '';
  error = '';
  flexible: FlexibleDateOption[] = [];

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.hotelsApi.getHotel(id).subscribe({
      next: h => { this.hotel = h; },
      error: (e: { error?: ApiError }) => { this.error = e.error?.message ?? 'Hotel not found.'; }
    });
  }

  load(): void {
    if (!this.hotel || !this.checkIn || !this.checkOut) return;
    if (this.checkOut <= this.checkIn) { this.dateError = 'Check-out must be after check-in.'; return; }
    if (this.checkIn < new Date().toISOString().slice(0, 10)) { this.dateError = 'Check-in cannot be in the past.'; return; }
    this.dateError = ''; this.flexible = [];
    this.hotelsApi.getHotel(this.hotel.id, this.checkIn, this.checkOut).subscribe({
      next: h => { this.hotel = h; },
      error: (e: { error?: ApiError }) => { this.dateError = e.error?.message ?? 'Could not check availability.'; }
    });
  }

  showFlexible(categoryId: number): void {
    if (!this.hotel || !this.checkIn || !this.checkOut) { this.dateError = 'Choose dates first.'; return; }
    this.hotelsApi.flexibleDates(this.hotel.id, categoryId, this.checkIn, this.checkOut)
      .subscribe({ next: o => { this.flexible = o; },
        error: (e: { error?: ApiError }) => { this.dateError = e.error?.message ?? 'Could not load flexible dates.'; } });
  }
}
