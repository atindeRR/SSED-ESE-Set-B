import { Component } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { HttpClient, provideHttpClient } from '@angular/common/http';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule],
  template: `<main>
    <header>
      <h1>Campus Eats</h1>
      <p>Order from the demo menu</p>
    </header>
    <p class="notice" *ngIf="message">{{ message }}</p>
    <section>
      <article *ngFor="let item of menu">
        <h2>{{ item.name }}</h2>
        <strong>₹{{ item.price }}</strong>
        <button (click)="order(item)">Place demo order</button>
      </article>
    </section>
    <div class="orders" *ngIf="orders.length > 0">
      <h3>Recent Persisted Orders</h3>
      <ul>
        <li *ngFor="let o of orders">
          <strong>{{ o.orderId }}</strong> — {{ o.itemsJson }}
        </li>
      </ul>
    </div>
  </main>`,
})
class AppComponent {
  menu: any[] = [];
  orders: any[] = [];
  message = '';

  constructor(private http: HttpClient) {
    this.http.get<any[]>('/api/menu').subscribe({
      next: (data) => (this.menu = data),
      error: () => (this.message = 'Backend unavailable'),
    });
    this.loadOrders();
  }

  loadOrders() {
    this.http.get<any[]>('/api/orders').subscribe({
      next: (data) => (this.orders = data),
      error: () => {},
    });
  }

  order(item: any) {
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
