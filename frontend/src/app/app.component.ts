import { Component } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink],
  template: `
    <header>
      <h1>Thomas Cook - Hotel Booking</h1>
      <nav>
        <a routerLink="/">Browse hotels</a>
        <a routerLink="/manage">Manage booking</a>
      </nav>
    </header>
    <main><router-outlet></router-outlet></main>
  `
})
export class AppComponent {}
