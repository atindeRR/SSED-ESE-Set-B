import { Component } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { HttpClient, provideHttpClient } from '@angular/common/http';
import { CommonModule } from '@angular/common';

interface MenuItem {
  id: number;
  name: string;
  category?: string;
  description?: string;
  price: number;
}

interface CartEntry {
  item: MenuItem;
  quantity: number;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule],
  template: `
    <main>
      <header>
        <div>
          <span class="badge">Kubernetes Demo App</span>
          <h1>Campus Eats</h1>
          <p>Online Food Ordering System — Browse the menu &amp; place demo orders</p>
        </div>
        <div class="header-meta" *ngIf="menu.length > 0">
          <span>{{ menu.length }} Menu Items</span>
          <span>{{ orders.length }} Recent Orders</span>
        </div>
      </header>

      <div class="banner success" *ngIf="message">{{ message }}</div>
      <div class="banner error" *ngIf="errorMessage">{{ errorMessage }}</div>

      <div class="layout">
        <section class="menu-grid">
          <article *ngFor="let item of menu">
            <span class="cat" *ngIf="item.category">{{ item.category }}</span>
            <h2>{{ item.name }}</h2>
            <p class="desc" *ngIf="item.description">{{ item.description }}</p>
            <div class="card-footer">
              <strong>&#8377;{{ item.price }}</strong>
              <div class="actions">
                <button class="secondary" (click)="addToCart(item)">+ Add</button>
                <button (click)="orderSingle(item)">Place demo order</button>
              </div>
            </div>
          </article>
        </section>

        <aside class="sidebar">
          <div class="panel">
            <h3>Demo Order Cart</h3>
            <label class="field">
              <span>Customer Name</span>
              <input
                type="text"
                [value]="customerName"
                (input)="customerName = $any($event.target).value"
                placeholder="Ayushi Mishra"
              />
            </label>
            <div *ngIf="cart.length === 0" class="muted">
              Click "+ Add" to build a multi-item order or use "Place demo order" directly.
            </div>
            <ul class="cart-list" *ngIf="cart.length > 0">
              <li *ngFor="let c of cart">
                <span>{{ c.item.name }} &times; {{ c.quantity }}</span>
                <span>&#8377;{{ c.item.price * c.quantity }}</span>
              </li>
            </ul>
            <div class="cart-total" *ngIf="cart.length > 0">
              <strong>Total: &#8377;{{ cartTotal() }}</strong>
              <button (click)="submitCart()" [disabled]="submitting">
                {{ submitting ? 'Submitting...' : 'Submit Cart Order' }}
              </button>
            </div>
          </div>

          <div class="panel">
            <h3>Recent Persisted Orders</h3>
            <div *ngIf="orders.length === 0" class="muted">No orders placed yet.</div>
            <ul class="orders-list" *ngIf="orders.length > 0">
              <li *ngFor="let o of orders.slice(0, 5)">
                <div class="order-top">
                  <strong>{{ o.orderId }}</strong>
                  <span class="status">{{ o.status }}</span>
                </div>
                <div class="order-meta">
                  {{ o.customerName }} &middot; &#8377;{{ o.totalAmount }}
                </div>
              </li>
            </ul>
          </div>
        </aside>
      </div>
    </main>
  `,
})
class AppComponent {
  menu: MenuItem[] = [];
  orders: any[] = [];
  cart: CartEntry[] = [];
  customerName = 'Ayushi Mishra';
  message = '';
  errorMessage = '';
  submitting = false;

  constructor(private http: HttpClient) {
    this.loadMenu();
    this.loadOrders();
  }

  loadMenu() {
    this.http.get<MenuItem[]>('/api/menu').subscribe({
      next: (data) => {
        this.menu = data;
        this.errorMessage = '';
      },
      error: () => {
        this.errorMessage = 'Backend unavailable — unable to load menu';
      },
    });
  }

  loadOrders() {
    this.http.get<any[]>('/api/orders').subscribe({
      next: (data) => (this.orders = data),
      error: () => {},
    });
  }

  addToCart(item: MenuItem) {
    const existing = this.cart.find((c) => c.item.id === item.id);
    if (existing) {
      existing.quantity += 1;
    } else {
      this.cart.push({ item, quantity: 1 });
    }
  }

  cartTotal(): number {
    return this.cart.reduce((sum, c) => sum + c.item.price * c.quantity, 0);
  }

  orderSingle(item: MenuItem) {
    this.placeOrder([{ ...item, quantity: 1 }]);
  }

  submitCart() {
    if (this.cart.length === 0) return;
    const payloadItems = this.cart.map((c) => ({ ...c.item, quantity: c.quantity }));
    this.placeOrder(payloadItems, true);
  }

  private placeOrder(items: any[], clearCart = false) {
    this.submitting = true;
    this.message = '';
    this.errorMessage = '';
    this.http
      .post<any>('/api/orders', {
        customerName: this.customerName || 'Guest Customer',
        items,
      })
      .subscribe({
        next: (data) => {
          this.submitting = false;
          this.message = `${data.message} — ${data.orderId} (Total: ₹${data.totalAmount})`;
          if (clearCart) this.cart = [];
          this.loadOrders();
        },
        error: () => {
          this.submitting = false;
          this.errorMessage = 'Could not place demo order';
        },
      });
  }
}

bootstrapApplication(AppComponent, { providers: [provideHttpClient()] }).catch(console.error);
