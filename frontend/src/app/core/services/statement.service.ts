import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  ProcessJobResponse,
  StatementListResponse,
  StatementStatusResponse,
  StatementSummaryResponse,
  StatementUploadResponse
} from '../models/statement.model';
import { InsightResponse } from '../models/insight.model';
import { PageResponse, TransactionResponse } from '../models/transaction.model';

@Injectable({ providedIn: 'root' })
export class StatementService {
  private readonly apiUrl = `${environment.apiUrl}/statements`;

  constructor(private http: HttpClient) {}

  upload(file: File): Observable<StatementUploadResponse> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<StatementUploadResponse>(`${this.apiUrl}/upload`, formData);
  }

  process(statementId: string): Observable<ProcessJobResponse> {
    return this.http.post<ProcessJobResponse>(`${this.apiUrl}/${statementId}/process`, {});
  }

  getStatus(statementId: string): Observable<StatementStatusResponse> {
    return this.http.get<StatementStatusResponse>(`${this.apiUrl}/${statementId}/status`);
  }

  listStatements(): Observable<StatementListResponse[]> {
    return this.http.get<StatementListResponse[]>(this.apiUrl);
  }

  getSummary(statementId: string): Observable<StatementSummaryResponse> {
    return this.http.get<StatementSummaryResponse>(`${this.apiUrl}/${statementId}/summary`);
  }

  getInsights(statementId: string): Observable<InsightResponse[]> {
    return this.http.get<InsightResponse[]>(`${this.apiUrl}/${statementId}/insights`);
  }

  getTransactions(
    statementId: string,
    page: number = 0,
    size: number = 20,
    categoryId?: string
  ): Observable<PageResponse<TransactionResponse>> {
    let params: Record<string, string | number> = { page, size };
    if (categoryId) {
      params['categoryId'] = categoryId;
    }
    return this.http.get<PageResponse<TransactionResponse>>(
      `${this.apiUrl}/${statementId}/transactions`,
      { params: params as Record<string, string> }
    );
  }
}
