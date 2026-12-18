import { Component, OnInit } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { HttpClient, provideHttpClient } from '@angular/common/http';
import { CommonModule } from '@angular/common';

interface MenuItem {
  id: number;
  name: string;
  description?: string;
  category?: string;
  price: number;
}

interface CartItem extends MenuItem {
  quantity: number;
}

interface OrderRecord {
  orderId: string;
  customerName: string;
  totalAmount: number;
  status: string;
  createdAt?: string;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule],
  template: `
    <main>
      <header class="hero">
        <div>
          <span class="badge">Campus Eats • Online Food Ordering</span>
          <h1>Fresh Food, Delivered Fast</h1>
          <p>Browse the live MySQL-backed menu, add items to your cart, and place a demo order.</p>
        </div>
        <div class="health-pill" [class.up]="backendStatus === 'ok'">
          <span class="dot"></span>
          <span>API: {{ backendStatus === 'ok' ? 'Healthy' : 'Checking...' }}</span>
        </div>
      </header>

      <div *ngIf="message" class="banner" [class.error]="isError">
        {{ message }}
      </div>

      <section class="layout">
        <div class="menu-panel">
          <div class="panel-header">
            <h2>Menu</h2>
            <button type="button" class="secondary" (click)="loadMenu()">Refresh Menu</button>
          </div>
          <div class="menu-grid">
            <article class="card" *ngFor="let item of menu">
              <div class="card-top">
                <span class="category">{{ item.category || 'Special' }}</span>
                <strong class="price">₹{{ item.price }}</strong>
              </div>
              <h3>{{ item.name }}</h3>
              <p class="desc">{{ item.description || 'Freshly prepared to order.' }}</p>
              <div class="actions">
                <button type="button" class="secondary" (click)="addToCart(item)">+ Add to Cart</button>
                <button type="button" (click)="orderSingle(item)">Place Demo Order</button>
              </div>
            </article>
          </div>
        </div>

        <aside class="sidebar">
          <div class="panel">
            <h2>Your Order Cart ({{ totalCount }})</h2>
            <label class="field">
              <span>Customer Name</span>
              <input
                type="text"
                [value]="customerName"
                (input)="onNameInput($event)"
                placeholder="Enter your name"
              />
            </label>
            <div *ngIf="cart.length === 0" class="muted">No items selected yet. Add items or click "Place Demo Order".</div>
            <ul class="cart-list" *ngIf="cart.length > 0">
              <li *ngFor="let c of cart">
                <div>
                  <strong>{{ c.name }}</strong>
                  <div class="muted">₹{{ c.price }} × {{ c.quantity }}</div>
                </div>
                <div class="qty-controls">
                  <button type="button" class="mini" (click)="updateQty(c, -1)">-</button>
                  <span>{{ c.quantity }}</span>
                  <button type="button" class="mini" (click)="updateQty(c, 1)">+</button>
                </div>
              </li>
            </ul>
            <div class="cart-footer" *ngIf="cart.length > 0">
              <div class="total-row">
                <span>Total</span>
                <strong>₹{{ cartTotal }}</strong>
              </div>
              <button type="button" class="primary-full" (click)="submitCartOrder()">
                Submit Demo Order
              </button>
            </div>
          </div>

          <div class="panel">
            <div class="panel-header">
              <h2>Recent Orders</h2>
              <button type="button" class="secondary" (click)="loadOrders()">Refresh</button>
            </div>
            <div *ngIf="orders.length === 0" class="muted">No orders placed yet.</div>
            <ul class="orders-list" *ngIf="orders.length > 0">
              <li *ngFor="let o of orders">
                <div class="order-top">
                  <strong>{{ o.orderId }}</strong>
                  <span class="status-tag">{{ o.status }}</span>
                </div>
                <div class="muted">{{ o.customerName }} • ₹{{ o.totalAmount }}</div>
              </li>
            </ul>
          </div>
        </aside>
      </section>
    </main>
  `,
})
class AppComponent implements OnInit {
  menu: MenuItem[] = [];
  cart: CartItem[] = [];
  orders: OrderRecord[] = [];
  customerName = 'Shiksha Agarwal';
  message = '';
  isError = false;
  backendStatus = 'checking';

  constructor(private http: HttpClient) {}

  ngOnInit(): void {
    this.checkHealth();
    this.loadMenu();
    this.loadOrders();
  }

  get totalCount(): number {
    return this.cart.reduce((sum, item) => sum + item.quantity, 0);
  }

  get cartTotal(): number {
    return this.cart.reduce((sum, item) => sum + item.price * item.quantity, 0);
  }

  onNameInput(event: Event): void {
    const target = event.target as HTMLInputElement | null;
    this.customerName = target ? target.value : '';
  }

  checkHealth(): void {
    this.http.get<{ status: string }>('/health').subscribe({
      next: (res) => (this.backendStatus = res.status || 'ok'),
      error: () => (this.backendStatus = 'down'),
    });
  }

  loadMenu(): void {
    this.http.get<MenuItem[]>('/api/menu').subscribe({
      next: (data) => {
        this.menu = data;
      },
      error: () => {
        this.isError = true;
        this.message = 'Backend unavailable';
      },
    });
  }

  loadOrders(): void {
    this.http.get<OrderRecord[]>('/api/orders').subscribe({
      next: (data) => {
        this.orders = data;
      },
      error: () => {},
    });
  }

  addToCart(item: MenuItem): void {
    const existing = this.cart.find((c) => c.id === item.id);
    if (existing) {
      existing.quantity += 1;
    } else {
      this.cart.push({ ...item, quantity: 1 });
    }
  }

  updateQty(item: CartItem, delta: number): void {
    item.quantity += delta;
    if (item.quantity <= 0) {
      this.cart = this.cart.filter((c) => c.id !== item.id);
    }
  }

  orderSingle(item: MenuItem): void {
    this.placeOrder([{ ...item, quantity: 1 }], false);
  }

  submitCartOrder(): void {
    if (this.cart.length === 0) return;
    this.placeOrder(this.cart, true);
  }

  private placeOrder(items: CartItem[], clearCart: boolean): void {
    this.http
      .post<any>('/api/orders', {
        customerName: this.customerName.trim() || 'Campus Guest',
        items,
      })
      .subscribe({
        next: (data) => {
          this.isError = false;
          this.message = `${data.message} — ${data.orderId} (Total: ₹${data.totalAmount})`;
          if (clearCart) {
            this.cart = [];
          }
          this.loadOrders();
        },
        error: () => {
          this.isError = true;
          this.message = 'Could not place order';
        },
      });
  }
}

bootstrapApplication(AppComponent, { providers: [provideHttpClient()] }).catch(console.error);
