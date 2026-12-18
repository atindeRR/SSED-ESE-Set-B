import { Component } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { HttpClient, provideHttpClient } from '@angular/common/http';
import { CommonModule } from '@angular/common';

@Component({
 selector: 'app-root', standalone: true, imports: [CommonModule],
 template: `<main><header><h1>Campus Kitchen</h1><p>Pick a dish for campus pickup</p></header>
 <p role="status" *ngIf="message">{{message}}</p><section><article *ngFor="let item of menu">
 <small>MENU  /  0{{item.id}}</small><h2>{{item.name}}</h2><strong>₹{{item.price}}</strong>
 <button (click)="order(item)">Place demo order</button></article></section></main>`,
})
class AppComponent {
 menu: any[] = []; message = '';
 constructor(private http: HttpClient) {
   this.http.get<any[]>('/api/menu').subscribe({next: data => this.menu=data, error: () => this.message='Backend unavailable'});
 }
 order(item: any) {
   this.http.post<any>('/api/orders', {items:[item]}).subscribe({
     next: data => this.message=data.message+' — '+data.orderId,
     error: () => this.message='Could not place order'
   });
 }
}
bootstrapApplication(AppComponent, {providers:[provideHttpClient()]}).catch(console.error);
