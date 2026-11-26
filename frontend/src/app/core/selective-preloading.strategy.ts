import { Injectable } from '@angular/core';
import { PreloadingStrategy, Route } from '@angular/router';
import { Observable, of } from 'rxjs';

/**
 * FIX (was: PreloadAllModules): preloading every lazy route defeats lazy
 * loading - the browser downloads the booking and manage modules even for
 * a visitor who only browses hotels. Only routes explicitly marked
 * data: { preload: true } are preloaded (currently just the hotel detail
 * route, the most likely next step after the list).
 */
@Injectable({ providedIn: 'root' })
export class SelectivePreloadingStrategy implements PreloadingStrategy {
  preload(route: Route, load: () => Observable<unknown>): Observable<unknown> {
    return route.data?.['preload'] === true ? load() : of(null);
  }
}
