import { Component, OnInit } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { HttpClient, provideHttpClient } from '@angular/common/http';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule],
  template: `
    <main>
      <header>
        <h1>Campus Eats</h1>
        <p>Online Food Ordering System &mdash; Order from the live menu</p>
      </header>

      <div class="status-banner" *ngIf="message" [class.error]="isError">
        {{ message }}
      </div>

      <section class="menu-grid">
        <article *ngFor="let item of menu">
          <h2>{{ item.name }}</h2>
          <strong>&#8377;{{ item.price }}</strong>
          <button (click)="order(item)">Place demo order</button>
        </article>
      </section>

      <section class="orders-panel" *ngIf="recentOrders.length > 0">
        <h2>Recent Orders (MySQL Persisted)</h2>
        <ul>
          <li *ngFor="let ord of recentOrders">
            <span><strong>{{ ord.orderId }}</strong></span>
            <span>&#8377;{{ ord.totalAmount }}</span>
          </li>
        </ul>
      </section>
    </main>
  `,
})
class AppComponent implements OnInit {
  menu: any[] = [];
  recentOrders: any[] = [];
  message = '';
  isError = false;

  constructor(private http: HttpClient) {}

  ngOnInit(): void {
    this.loadMenu();
    this.loadOrders();
  }

  loadMenu(): void {
    this.http.get<any[]>('/api/menu').subscribe({
      next: data => {
        this.menu = data;
      },
      error: () => {
        this.isError = true;
        this.message = 'Backend unavailable';
      }
    });
  }

  loadOrders(): void {
    this.http.get<any[]>('/api/orders').subscribe({
      next: data => {
        this.recentOrders = data;
      },
      error: () => {}
    });
  }

  order(item: any): void {
    this.isError = false;
    this.http.post<any>('/api/orders', { items: [item] }).subscribe({
      next: data => {
        this.message = `${data.message} — ${data.orderId} (₹${data.totalAmount})`;
        this.loadOrders();
      },
      error: () => {
        this.isError = true;
        this.message = 'Could not place order';
      }
    });
  }
}

bootstrapApplication(AppComponent, { providers: [provideHttpClient()] }).catch(console.error);
