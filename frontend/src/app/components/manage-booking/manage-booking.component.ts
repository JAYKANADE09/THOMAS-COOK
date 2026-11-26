import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { BookingService } from '../../services/booking.service';
import { ApiError, Booking } from '../../models';

@Component({
  selector: 'app-manage-booking',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="card">
      <h2>Manage booking</h2>
      <p class="muted">Enter your booking reference and the email used at booking time.</p>
      <label for="ref">Booking reference</label>
      <input id="ref" [(ngModel)]="reference" placeholder="e.g. TC-AB12CD34">
      <label for="email">Email</label>
      <input id="email" type="email" [(ngModel)]="email" placeholder="you@example.com">
      <p style="margin-top: 16px"><button (click)="lookup()">Find booking</button></p>
      @if (error) { <div class="error">{{ error }}</div> }
      @if (booking) {
        <hr>
        <p><strong>{{ booking.roomCategoryName }}</strong> · {{ booking.nights }} night(s)</p>
        <p>{{ booking.checkIn }} to {{ booking.checkOut }} · Total ₹{{ booking.totalAmount }}</p>
        <p>Status: <strong>{{ booking.status }}</strong></p>
        @if (booking.status === 'CONFIRMED') {
          <button class="secondary" (click)="cancel()">Cancel booking</button>
          <p class="muted">Cancelling releases the room for other guests immediately.</p>
        }
      }
    </div>
  `
})
export class ManageBookingComponent {
  private bookings = inject(BookingService);
  reference = ''; email = '';
  booking: Booking | null = null;
  error = '';

  lookup(): void {
    this.error = ''; this.booking = null;
    this.bookings.get(this.reference.trim(), this.email.trim()).subscribe({
      next: b => { this.booking = b; },
      error: (e: { error?: ApiError }) => { this.error = e.error?.message ?? 'Booking not found.'; }
    });
  }

  cancel(): void {
    if (!this.booking?.reference) return;
    this.bookings.cancel(this.booking.reference, this.email.trim()).subscribe({
      next: b => { this.booking = b; },
      error: (e: { error?: ApiError }) => { this.error = e.error?.message ?? 'Could not cancel.'; }
    });
  }
}
