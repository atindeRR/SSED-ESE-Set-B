import { Component } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { HttpClient, provideHttpClient } from '@angular/common/http';
import { CommonModule } from '@angular/common';

interface MenuItem {
  id: number;
  name: string;
  price: number;
}

interface OrderRecord {
  orderId: string;
  itemsSummary: string;
  totalAmount: number;
  createdAt: string;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule],
  template: `
    <main>
      <header>
        <h1>Campus Eats</h1>
        <p>Online Food Ordering System — Demo Menu</p>
      </header>

      <p class="status" *ngIf="message">{{ message }}</p>

      <section>
        <article *ngFor="let item of menu">
          <h2>{{ item.name }}</h2>
          <strong>₹{{ item.price }}</strong>
          <button (click)="order(item)">Place demo order</button>
        </article>
      </section>

      <section class="orders" *ngIf="orders.length > 0">
        <article class="orders-card">
          <h2>Recent Orders (MySQL Persisted)</h2>
          <ul>
            <li *ngFor="let o of orders">
              <strong>{{ o.orderId }}</strong> — {{ o.itemsSummary }} (₹{{ o.totalAmount }})
            </li>
          </ul>
        </article>
      </section>
    </main>
  `,
})
class AppComponent {
  menu: MenuItem[] = [];
  orders: OrderRecord[] = [];
  message = '';

  constructor(private http: HttpClient) {
    this.loadMenu();
    this.loadOrders();
  }

  loadMenu() {
    this.http.get<MenuItem[]>('/api/menu').subscribe({
      next: (data) => (this.menu = data),
      error: () => (this.message = 'Backend unavailable'),
    });
  }

  loadOrders() {
    this.http.get<OrderRecord[]>('/api/orders').subscribe({
      next: (data) => (this.orders = data),
      error: () => {},
    });
  }

  order(item: MenuItem) {
    this.http.post<any>('/api/orders', { items: [item] }).subscribe({
      next: (data) => {
        this.message = data.message + ' — ' + data.orderId;
        this.loadOrders();
      },
      error: () => (this.message = 'Could not place order'),
    });
  }
}

bootstrapApplication(AppComponent, { providers: [provideHttpClient()] }).catch(console.error);
