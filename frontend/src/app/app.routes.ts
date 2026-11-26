import { Routes } from '@angular/router';
import { HotelListComponent } from './components/hotel-list/hotel-list.component';

export const routes: Routes = [
  { path: '', component: HotelListComponent },
  {
    path: 'hotels/:id',
    loadComponent: () => import('./components/hotel-detail/hotel-detail.component')
      .then(m => m.HotelDetailComponent),
    data: { preload: true } // the only preloaded lazy route
  },
  {
    path: 'book/:hotelId/:categoryId',
    loadComponent: () => import('./components/booking-form/booking-form.component')
      .then(m => m.BookingFormComponent)
  },
  {
    path: 'manage',
    loadComponent: () => import('./components/manage-booking/manage-booking.component')
      .then(m => m.ManageBookingComponent)
  },
  { path: '**', redirectTo: '' }
];
