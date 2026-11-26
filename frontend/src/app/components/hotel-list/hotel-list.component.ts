import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { HotelService } from '../../services/hotel.service';
import { ApiError, Hotel } from '../../models';

@Component({
  selector: 'app-hotel-list',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <h2>Find your stay</h2>
    <div class="card">
      <div class="row">
        <div><label for="loc">Location</label>
          <input id="loc" [(ngModel)]="location" placeholder="e.g. Goa, Mumbai"></div>
        <div><button style="margin-top: 32px" (click)="load()">Search</button></div>
      </div>
      <p class="muted">Pick a hotel, choose dates on its page, and see live availability
      for every room category before you book.</p>
    </div>
    @if (error) { <div class="error">{{ error }}</div> }
    @if (loading) { <p>Loading hotels...</p> }
    @for (hotel of hotels; track hotel.id) {
      <div class="card">
        <h3>{{ hotel.name }} <span class="muted">{{ '★'.repeat(hotel.starRating) }}</span></h3>
        <p class="muted">{{ hotel.location }}</p>
        <p>{{ hotel.description }}</p>
        <p>
          @for (a of hotel.amenities; track a) { <span class="badge">{{ a }}</span> }
        </p>
        <p>From <span class="price">₹{{ cheapest(hotel) }}</span> / night</p>
        <a [routerLink]="['/hotels', hotel.id]"><button>View rooms</button></a>
      </div>
    }
    @if (!loading && hotels.length === 0) { <p>No hotels match that location yet.</p> }
  `
})
export class HotelListComponent implements OnInit {
  private hotelsApi = inject(HotelService);
  hotels: Hotel[] = [];
  location = '';
  loading = false;
  error = '';

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading = true; this.error = '';
    this.hotelsApi.search(this.location || undefined).subscribe({
      next: h => { this.hotels = h; this.loading = false; },
      error: (e: { error?: ApiError }) => {
        this.error = e.error?.message ?? 'Could not load hotels. Please try again.';
        this.loading = false;
      }
    });
  }

  cheapest(hotel: Hotel): number {
    return Math.min(...hotel.roomCategories.map(c => c.pricePerNight));
  }
}
