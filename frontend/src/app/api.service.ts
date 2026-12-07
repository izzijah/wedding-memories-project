import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../environments/environment';

export interface RsvpRequest {
  name: string;
  phone: string;
  attending: boolean;
  pax: number;
  message: string;
}

export interface RsvpResponse {
  id: number;
  message: string;
}

export interface RsvpEntry extends RsvpRequest {
  id: number;
  createdAt: string;
}

export interface RsvpStats {
  total: number;
  attending: number;
  notAttending: number;
  guests: number;
}

export interface Wish {
  name: string;
  message: string;
}

@Injectable({providedIn: 'root'})
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = environment.apiUrl;

  submitRsvp(request: RsvpRequest): Observable<RsvpResponse> {
    return this.http.post<RsvpResponse>(`${this.apiUrl}/rsvps`, request);
  }

  getAdminRsvps(token: string): Observable<RsvpEntry[]> {
    return this.http.get<RsvpEntry[]>(`${this.apiUrl}/admin/rsvps`, {headers: {'X-Admin-Token': token}});
  }

  getAdminStats(token: string): Observable<RsvpStats> {
    return this.http.get<RsvpStats>(`${this.apiUrl}/admin/stats`, {headers: {'X-Admin-Token': token}});
  }

  getWishes(): Observable<Wish[]> {
    return this.http.get<Wish[]>(`${this.apiUrl}/wishes`);
  }

  exportCsv(token: string): Observable<Blob> {
    return this.http.get(`${this.apiUrl}/admin/rsvps.csv`, {
      headers: {'X-Admin-Token': token},
      responseType: 'blob'
    });
  }
}
