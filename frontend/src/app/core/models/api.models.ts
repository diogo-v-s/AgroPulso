export type Role = 'ADMIN' | 'AGRONOMO' | 'PRODUTOR';
export type IndicatorStatus = 'OK' | 'ATTENTION' | 'CRITICAL';
export type AlertStatus = 'OPEN' | 'ACKNOWLEDGED' | 'RESOLVED';
export type Severity = 'INFO' | 'WARNING' | 'CRITICAL';

export interface User {
  id: string;
  name: string;
  email: string;
  role: Role;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  user: User;
}

export interface Crop {
  id: string;
  name: string;
  baseTempC: number;
  maxStressTempC: number;
  minStressTempC: number;
  referenceRain14d: number;
  referenceRain30d: number;
  cycleDays: number;
}

export interface CropStage {
  code: string;
  name: string;
  gddStart: number;
  sortOrder: number;
}

export interface Property {
  id: string;
  name: string;
  address: string | null;
  latitude: number | null;
  longitude: number | null;
  city: string | null;
  state: string | null;
}

export interface Plot {
  id: string;
  propertyId: string;
  name: string;
  areaHa: number | null;
  latitude: number | null;
  longitude: number | null;
  cropId: string | null;
  cropName: string | null;
  plantingDate: string | null;
}

export interface Indicator {
  plotId: string;
  calculatedDate: string;
  gddAccumulated: number | null;
  heatStressDays: number | null;
  coldStressDays: number | null;
  rain14dMm: number | null;
  rain30dMm: number | null;
  dryDays: number | null;
  forecastRain7dMm: number | null;
  forecastTempMax: number | null;
  forecastTempMin: number | null;
  forecastDryDays: number | null;
  forecastHumidity: number | null;
  status: IndicatorStatus;
  stageCode: string | null;
  stageName: string | null;
  nextStageName: string | null;
  gddToNextStage: number | null;
}

export interface Alert {
  id: string;
  plotId: string;
  plotName: string | null;
  type: string;
  severity: Severity;
  title: string;
  message: string;
  alertDate: string;
  status: AlertStatus;
  resolutionNote: string | null;
  resolvedBy: string | null;
  resolvedAt: string | null;
}

export interface DailyRain {
  date: string;
  rainMm: number | null;
}

export interface RainSeries {
  plotId: string;
  plotName: string;
  days: DailyRain[];
}

export interface PlotMapPoint {
  plotId: string;
  name: string;
  propertyName: string | null;
  latitude: number | null;
  longitude: number | null;
  status: IndicatorStatus;
}

export interface RainReading {
  id: string;
  plotId: string;
  date: string;
  rainMm: number;
  note: string | null;
  recordedBy: string | null;
  createdAt: string;
}

export interface RainComparison {
  date: string;
  manualMm: number;
  automaticMm: number | null;
  deltaMm: number | null;
}

export interface FieldActivity {
  id: string;
  plotId: string;
  date: string;
  type: string;
  product: string | null;
  note: string | null;
  recordedBy: string | null;
  createdAt: string;
}

export interface FieldDiaryResponse {
  plotId: string;
  plotName: string;
  days: number;
  readings: RainReading[];
  comparison: RainComparison[];
  manualTotalMm: number;
  automaticTotalMm: number;
  ratio: number | null;
  activities: FieldActivity[];
}

export interface Dashboard {
  totalProperties: number;
  totalPlots: number;
  openAlerts: number;
  indicators: Indicator[];
  recentAlerts: Alert[];
  plots: PlotMapPoint[];
}

export type SprayClassification = 'IDEAL' | 'ATTENTION' | 'UNFAVORABLE';

export interface SprayThresholds {
  windMinMs: number;
  windMaxMs: number;
  humidityMinPct: number;
  humidityMaxPct: number;
  tempMaxC: number;
  rainProbabilityMaxPct: number;
  rainMmMax: number;
}

export interface SprayWindow {
  start: string;
  end: string;
  tempC: number | null;
  humidityPct: number | null;
  windSpeedMs: number | null;
  rainProbabilityPct: number | null;
  rainMm: number | null;
  classification: SprayClassification;
  reasons: string[];
}

export interface SprayWindowResponse {
  plotId: string;
  plotName: string;
  source: string;
  demo: boolean;
  thresholds: SprayThresholds;
  windows: SprayWindow[];
}

export interface ForecastPointDto {
  time: string;
  temp: number | null;
  humidity: number | null;
  rainMm: number | null;
  windSpeedMs: number | null;
  rainProbabilityPct: number | null;
}

export interface PlotDetail {
  plot: Plot;
  indicators: Indicator[];
  forecast: ForecastPointDto[];
  forecastSource: string;
}

export interface ApiError {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  fieldErrors?: Record<string, string>;
  referenceId?: string;
}
