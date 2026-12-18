import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { MenuItem, Order, OrderRequest } from './models';

@Injectable({ providedIn: 'root' })
export class FoodService {
  private http = inject(HttpClient);

  getMenu(): Observable<MenuItem[]> {
    return this.http.get<MenuItem[]>('/api/menu');
  }

  placeOrder(req: OrderRequest): Observable<Order> {
    return this.http.post<Order>('/api/orders', req);
  }

  getOrders(): Observable<Order[]> {
    return this.http.get<Order[]>('/api/orders');
  }
}
