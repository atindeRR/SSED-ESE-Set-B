import { Component } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { HttpClient, provideHttpClient } from '@angular/common/http';
import { CommonModule } from '@angular/common';

@Component({
 selector: 'app-root', standalone: true, imports: [CommonModule],
 template: `<main><header><h1>Campus Eats</h1><p>Order from the demo menu</p></header>
 <p class="message" *ngIf="message">{{message}}</p><section><article *ngFor="let item of menu">
 <h2>{{item.name}}</h2><strong>₹{{item.price}}</strong>
 <button (click)="order(item)">Place demo order</button></article></section>
 <aside *ngIf="orders.length"><h3>Recent orders (stored in MySQL)</h3>
 <table><tr><th>Order</th><th>Total</th><th>Placed at</th></tr>
 <tr *ngFor="let o of orders"><td>{{o.orderId}}</td><td>₹{{o.total}}</td><td>{{o.createdAt}}</td></tr></table></aside></main>`,
})
class AppComponent {
 menu: any[] = []; orders: any[] = []; message = '';
 constructor(private http: HttpClient) {
   this.http.get<any[]>('/api/menu').subscribe({next: data => this.menu=data, error: () => this.message='Backend unavailable'});
   this.loadOrders();
 }
 loadOrders() {
   this.http.get<any[]>('/api/orders').subscribe({next: data => this.orders=data, error: () => this.orders=[]});
 }
 order(item: any) {
   this.http.post<any>('/api/orders', {items:[item]}).subscribe({
     next: data => { this.message=data.message+' — '+data.orderId; this.loadOrders(); },
     error: () => this.message='Could not place order'
   });
 }
}
bootstrapApplication(AppComponent, {providers:[provideHttpClient()]}).catch(console.error);
