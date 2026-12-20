import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export type Action = 'INSERT' | 'UPDATE' | 'CANCEL';
export type Side = 'BUY' | 'SELL';
export type Outcome = 'APPLIED' | 'STALE' | 'DUPLICATE';

export interface TransactionRequest {
  tradeId: number;
  version: number;
  securityCode: string;
  quantity: number;
  action: Action;
  side: Side;
}

export interface Position {
  securityCode: string;
  quantity: number;
}

export interface TransactionRecord extends TransactionRequest {
  id: number;
  outcome: Outcome;
  receivedAt: string;
}

export interface ProcessingResult {
  tradeId: number;
  version: number;
  outcome: Outcome;
}

/** Calls are relative: the dev server proxies /api to :8080, and nginx does the same in Docker. */
@Injectable({ providedIn: 'root' })
export class PositionApi {
  private readonly http = inject(HttpClient);

  submit(request: TransactionRequest): Observable<ProcessingResult> {
    return this.http.post<ProcessingResult>('/api/transactions', request);
  }

  positions(): Observable<Position[]> {
    return this.http.get<Position[]>('/api/positions');
  }

  transactions(): Observable<TransactionRecord[]> {
    return this.http.get<TransactionRecord[]>('/api/transactions');
  }
}
