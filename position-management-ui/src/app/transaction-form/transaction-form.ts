import { Component, EventEmitter, Output, inject } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { PositionApi, TransactionRequest } from '../position-api';

@Component({
  selector: 'app-transaction-form',
  standalone: true,
  imports: [FormsModule, MatCardModule, MatFormFieldModule, MatInputModule, MatSelectModule, MatButtonModule],
  template: `
    <mat-card>
      <mat-card-header><mat-card-title>Submit a transaction</mat-card-title></mat-card-header>
      <mat-card-content>
        <form #txnForm="ngForm" (ngSubmit)="submit(txnForm)" class="grid">
          <mat-form-field>
            <mat-label>Trade ID</mat-label>
            <input matInput name="tradeId" [(ngModel)]="model.tradeId" required type="number" min="1" />
          </mat-form-field>
          <mat-form-field>
            <mat-label>Version</mat-label>
            <input matInput name="version" [(ngModel)]="model.version" required type="number" min="1" />
          </mat-form-field>
          <mat-form-field>
            <mat-label>Security code</mat-label>
            <input matInput name="securityCode" [(ngModel)]="model.securityCode" required maxlength="20" />
          </mat-form-field>
          <mat-form-field>
            <mat-label>Quantity</mat-label>
            <input matInput name="quantity" [(ngModel)]="model.quantity" required type="number" min="1" />
          </mat-form-field>
          <mat-form-field>
            <mat-label>Action</mat-label>
            <mat-select name="action" [(ngModel)]="model.action" required>
              <mat-option value="INSERT">INSERT</mat-option>
              <mat-option value="UPDATE">UPDATE</mat-option>
              <mat-option value="CANCEL">CANCEL</mat-option>
            </mat-select>
          </mat-form-field>
          <mat-form-field>
            <mat-label>Side</mat-label>
            <mat-select name="side" [(ngModel)]="model.side" required>
              <mat-option value="BUY">BUY</mat-option>
              <mat-option value="SELL">SELL</mat-option>
            </mat-select>
          </mat-form-field>
          <button mat-flat-button type="submit" [disabled]="!txnForm.valid">Submit</button>
        </form>
        @if (message) {
          <p class="message" [class.error]="isError">{{ message }}</p>
        }
      </mat-card-content>
    </mat-card>
  `,
  styles: [`
    .grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0 16px; }
    button { grid-column: span 2; }
    .message { margin-top: 12px; font-weight: 500; }
    .error { color: #b00020; }
  `],
})
export class TransactionFormComponent {
  private readonly api = inject(PositionApi);
  @Output() submitted = new EventEmitter<void>();

  model: Partial<TransactionRequest> = { version: 1, action: 'INSERT', side: 'BUY' };
  message = '';
  isError = false;

  submit(form: NgForm): void {
    this.api.submit(this.model as TransactionRequest).subscribe({
      next: result => {
        this.isError = false;
        this.message = `Trade ${result.tradeId} v${result.version}: ${result.outcome}`;
        this.submitted.emit();
      },
      error: (err: HttpErrorResponse) => {
        this.isError = true;
        this.message = err.error?.detail ?? 'Request failed';
      },
    });
  }
}
