import { DailyRain } from '../../core/models/api.models';

/** Soma acumulada dia a dia; null preserva a lacuna de dias sem leitura. */
export function cumulativeRain(days: DailyRain[]): (number | null)[] {
  let total = 0;
  return days.map(day => {
    if (day.rainMm == null) return null;
    total += day.rainMm;
    return Math.round(total * 10) / 10;
  });
}
