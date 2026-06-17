import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, shareReplay } from 'rxjs';
import { environment } from '../../../environments/environment';
import { CategoryResponse } from '../models/category.model';

@Injectable({ providedIn: 'root' })
export class CategoryService {
  private readonly apiUrl = `${environment.apiUrl}/categories`;
  private categories$: Observable<CategoryResponse[]> | null = null;

  constructor(private http: HttpClient) {}

  getCategories(): Observable<CategoryResponse[]> {
    if (!this.categories$) {
      this.categories$ = this.http.get<CategoryResponse[]>(this.apiUrl).pipe(shareReplay(1));
    }
    return this.categories$;
  }

  clearCache(): void {
    this.categories$ = null;
  }
}
