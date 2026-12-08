import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from '../../environments/environment';
import { Product, ProductRequest } from '../models/product';
import { Observable, map } from 'rxjs';

const sortSizes = (sizes: string[]) =>
  [...sizes].sort((a, b) => Number(a) - Number(b) || a.localeCompare(b));
const normalize = (p: Product): Product => ({ ...p, sizes: sortSizes(p.sizes) });

@Injectable({ providedIn: 'root' })
export class ProductService {
  private http = inject(HttpClient);
  private baseUrl = `${environment.apiUrl}/products`;

  getAll(brand?: string, size?: string): Observable<Product[]> {
  let params = new HttpParams();
  if (brand) params = params.set('brand', brand);
  if (size) params = params.set('size', size);
  return this.http
    .get<Product[]>(this.baseUrl, { params })
    .pipe(map((list) => list.map(normalize)));
  }

  getById(id: string): Observable<Product> {
    return this.http.get<Product>(`${this.baseUrl}/${id}`).pipe(map(normalize));
  }
  create(request: ProductRequest): Observable<Product> {
  return this.http.post<Product>(this.baseUrl, request);
  }
  update(id: string, request: ProductRequest): Observable<Product> {
  return this.http.put<Product>(`${this.baseUrl}/${id}`, request);
  }
  delete(id: string): Observable<void> {
  return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}