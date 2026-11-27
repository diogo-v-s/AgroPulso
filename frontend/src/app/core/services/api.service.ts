import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { apiBase } from '../api-base';
import { Observable } from 'rxjs';
import {
  Alert, Crop, CropStage, Dashboard, FieldActivity, FieldDiaryResponse, Indicator, Plot, PlotDetail,
  Property, RainReading, RainSeries, SprayWindowResponse
} from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);
  private get base(): string { return apiBase(); }

  crops(): Observable<Crop[]> { return this.http.get<Crop[]>(`${this.base}/crops`); }
  cropStages(cropId: string): Observable<CropStage[]> {
    return this.http.get<CropStage[]>(`${this.base}/crops/${cropId}/stages`);
  }

  properties(): Observable<Property[]> { return this.http.get<Property[]>(`${this.base}/properties`); }
  createProperty(data: Partial<Property>): Observable<Property> {
    return this.http.post<Property>(`${this.base}/properties`, data);
  }
  deleteProperty(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/properties/${id}`);
  }

  plots(propertyId: string): Observable<Plot[]> {
    return this.http.get<Plot[]>(`${this.base}/properties/${propertyId}/plots`);
  }
  createPlot(propertyId: string, data: Partial<Plot>): Observable<Plot> {
    return this.http.post<Plot>(`${this.base}/properties/${propertyId}/plots`, data);
  }
  deletePlot(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/plots/${id}`);
  }
  indicators(plotId: string): Observable<Indicator[]> {
    return this.http.get<Indicator[]>(`${this.base}/plots/${plotId}/indicators`);
  }
  plotDetail(plotId: string): Observable<PlotDetail> {
    return this.http.get<PlotDetail>(`${this.base}/plots/${plotId}/detail`);
  }
  rainSeries(plotId: string, days = 14): Observable<RainSeries> {
    return this.http.get<RainSeries>(`${this.base}/plots/${plotId}/rain-series`, { params: { days } });
  }
  sprayWindows(plotId: string): Observable<SprayWindowResponse> {
    return this.http.get<SprayWindowResponse>(`${this.base}/plots/${plotId}/spray-windows`);
  }
  fieldDiary(plotId: string, days = 14): Observable<FieldDiaryResponse> {
    return this.http.get<FieldDiaryResponse>(`${this.base}/plots/${plotId}/field-diary`, { params: { days } });
  }
  saveRainReading(plotId: string, data: { date: string; rainMm: number; note: string }): Observable<RainReading> {
    return this.http.post<RainReading>(`${this.base}/plots/${plotId}/field-diary/rain`, data);
  }
  deleteRainReading(plotId: string, readingId: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/plots/${plotId}/field-diary/rain/${readingId}`);
  }
  addFieldActivity(plotId: string, data: { date: string; type: string; product: string; note: string }): Observable<FieldActivity> {
    return this.http.post<FieldActivity>(`${this.base}/plots/${plotId}/field-diary/activities`, data);
  }
  deleteFieldActivity(plotId: string, activityId: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/plots/${plotId}/field-diary/activities/${activityId}`);
  }

  alerts(status = 'OPEN'): Observable<Alert[]> {
    return this.http.get<Alert[]>(`${this.base}/alerts`, { params: { status } });
  }
  updateAlertStatus(id: string, status: string, resolutionNote?: string | null): Observable<Alert> {
    return this.http.patch<Alert>(`${this.base}/alerts/${id}/status?status=${status}`,
      { resolutionNote: resolutionNote ?? null });
  }

  dashboard(propertyId?: string | null): Observable<Dashboard> {
    return this.http.get<Dashboard>(`${this.base}/dashboard`,
      propertyId ? { params: { propertyId } } : {});
  }
}
