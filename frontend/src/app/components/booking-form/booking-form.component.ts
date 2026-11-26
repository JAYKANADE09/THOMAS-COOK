import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { BookingService } from '../../services/booking.service';
import { ApiError, Booking } from '../../models';

@Component({
  selector: 'app-booking-form',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <a routerLink="/">← Back to hotels</a>
    <div class="card">
      <h2>Book your room</h2>
      <div class="row">
        <div><label for="in">Check-in</label><input id="in" type="date" [(ngModel)]="checkIn" (change)="refreshQuote()"></div>
        <div><label for="out">Check-out</label><input id="out" type="date" [(ngModel)]="checkOut" (change)="refreshQuote()"></div>
      </div>
      @if (quote) {
        <p>Room: <strong>{{ quote.roomCategoryName }}</strong> · {{ quote.nights }} night(s)</p>
        <p>Total (priced by the backend): <span class="price">₹{{ quote.totalAmount }}</span></p>
        @if (quote.availableRooms === 0) { <div class="error">This room is sold out for the selected dates. Try different dates.</div> }
      }
      <label for="name">Your name</label>
      <input id="name" [(ngModel)]="guestName" placeholder="Full name">
      <label for="email">Email</label>
      <input id="email" type="email" [(ngModel)]="guestEmail" placeholder="you@example.com">
      @if (error) { <div class="error">{{ error }}</div> }
      @if (fieldErrors) { <div class="error">@for (e of fieldErrors | keyvalue; track e.key) { {{ e.key }}: {{ e.value }}<br> } </div> }
      <p style="margin-top: 16px"><button (click)="submit()" [disabled]="busy || (quote?.availableRooms === 0)">Confirm booking</button></p>
      @if (confirmed) {
        <div class="success">
          <strong>Booking confirmed!</strong><br>
          Reference: <strong>{{ confirmed.reference }}</strong> - keep it safe, you need it with your email to manage or cancel.<br>
          Total paid (simulated, no payment in scope): ₹{{ confirmed.totalAmount }}
        </div>
        <p><a routerLink="/manage">Manage this booking</a></p>
      }
    </div>
  `
})
export class BookingFormComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private bookings = inject(BookingService);
  hotelId = 0; categoryId = 0;
  checkIn = ''; checkOut = '';
  guestName = ''; guestEmail = '';
  quote: Booking | null = null;
  confirmed: Booking | null = null;
  error = ''; busy = false;
  fieldErrors: Record<string, string> | null = null;

  ngOnInit(): void {
    this.hotelId = Number(this.route.snapshot.paramMap.get('hotelId'));
    this.categoryId = Number(this.route.snapshot.paramMap.get('categoryId'));
    this.checkIn = this.route.snapshot.queryParamMap.get('checkIn') ?? '';
    this.checkOut = this.route.snapshot.queryParamMap.get('checkOut') ?? '';
    this.refreshQuote();
  }

  refreshQuote(): void {
    if (!this.checkIn || !this.checkOut || this.checkOut <= this.checkIn) return;
    this.bookings.quote(this.categoryId, this.checkIn, this.checkOut).subscribe({
      next: q => { this.quote = q; this.error = ''; },
      error: (e: { error?: ApiError }) => { this.error = e.error?.message ?? 'Could not price this stay.'; }
    });
  }

  submit(): void {
    this.error = ''; this.fieldErrors = null; this.busy = true;
    this.bookings.create({ hotelId: this.hotelId, roomCategoryId: this.categoryId,
      guestName: this.guestName, guestEmail: this.guestEmail,
      checkIn: this.checkIn, checkOut: this.checkOut }).subscribe({
      next: b => { this.confirmed = b; this.busy = false; },
      error: (e: { error?: ApiError }) => {
        this.error = e.error?.message ?? 'Booking failed. Please try again.';
        this.fieldErrors = e.error?.fieldErrors ?? null;
        this.busy = false;
      }
    });
  }
}
