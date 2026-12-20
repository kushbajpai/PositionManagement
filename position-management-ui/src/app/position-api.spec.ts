import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { PositionApi } from './position-api';

describe('PositionApi', () => {
  let api: PositionApi;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    api = TestBed.inject(PositionApi);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('posts transactions as JSON to /api/transactions', () => {
    const request = { tradeId: 1, version: 1, securityCode: 'REL', quantity: 50, action: 'INSERT', side: 'BUY' } as const;
    api.submit(request).subscribe(result => expect(result.outcome).toBe('APPLIED'));

    const req = http.expectOne('/api/transactions');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(request);
    req.flush({ tradeId: 1, version: 1, outcome: 'APPLIED' });
  });

  it('reads positions from /api/positions', () => {
    api.positions().subscribe(positions => expect(positions).toEqual([{ securityCode: 'REL', quantity: 60 }]));
    http.expectOne('/api/positions').flush([{ securityCode: 'REL', quantity: 60 }]);
  });
});
