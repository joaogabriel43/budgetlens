import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { TransactionResponse, UpdateCategoryRequest } from '../models/transaction.model';

@Injectable({ providedIn: 'root' })
export class TransactionService {
  private readonly apiUrl = `${environment.apiUrl}/transactions`;

  constructor(private http: HttpClient) {}

  updateCategory(transactionId: string, categoryId: string): Observable<TransactionResponse> {
    const body: UpdateCategoryRequest = { categoryId };
    return this.http.patch<TransactionResponse>(`${this.apiUrl}/${transactionId}/category`, body);
  }
}
