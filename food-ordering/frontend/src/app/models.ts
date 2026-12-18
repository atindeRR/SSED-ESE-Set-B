export interface MenuItem {
  id: number;
  name: string;
  description: string;
  category: string;
  price: number;
  emoji: string;
}

export interface OrderLine {
  id?: number;
  menuItemId: number;
  itemName: string;
  quantity: number;
  unitPrice: number;
}

export interface Order {
  id: number;
  customerName: string;
  phone?: string;
  address?: string;
  total: number;
  status: string;
  createdAt: string;
  items: OrderLine[];
}

export interface OrderRequest {
  customerName: string;
  phone: string;
  address: string;
  items: { menuItemId: number; quantity: number }[];
}
