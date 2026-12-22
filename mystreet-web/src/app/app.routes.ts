import { Routes } from '@angular/router';
import { ProductList } from './pages/product-list/product-list';
import { ProductDetail } from './product-detail/product-detail';
import { Login } from './login/login';
import { Register } from './register/register';
import { authGuard } from './guards/auth.guard';
import { adminGuard } from './guards/admin.guard';
import { Orders } from './orders/orders';
import { AdminPanel } from './admin-panel/admin-panel';
import { Cart } from './cart/cart';
import { Checkout } from './checkout/checkout';
import { OrderDetail } from './order-detail/order-detail';
import { ProductForm } from './product-form/product-form';


export const routes: Routes = [
  { path: '', title: 'Catálogo | MyStreeT', component: ProductList },
  { path: 'products/:id', title: 'Producto | MyStreeT', component: ProductDetail },
  { path: 'cart', title: 'Carrito | MyStreeT', component: Cart },
  { path: 'checkout', title: 'Confirmar pedido | MyStreeT', component: Checkout, canActivate: [authGuard] },
  { path: 'login', title: 'Iniciar sesión | MyStreeT', component: Login },
  { path: 'register', title: 'Crear cuenta | MyStreeT', component: Register },
  { path: 'orders', title: 'Mis pedidos | MyStreeT', component: Orders, canActivate: [authGuard] },
  { path: 'orders/:id', title: 'Pedido | MyStreeT', component: OrderDetail, canActivate: [authGuard] },
  { path: 'admin', title: 'Productos | MyStreeT', component: AdminPanel, canActivate: [adminGuard] },
  { path: 'admin/products/new', title: 'Nuevo producto | MyStreeT', component: ProductForm, canActivate: [adminGuard] },
  { path: 'admin/products/:id/edit', title: 'Editar producto | MyStreeT', component: ProductForm, canActivate: [adminGuard] },
];
