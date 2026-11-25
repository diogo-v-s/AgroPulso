import { describe, expect, it } from 'vitest';
import { cumulativeRain } from './dashboard-chart';

describe('cumulativeRain', () => {
  it('acumula os milimetros dia a dia', () => {
    expect(cumulativeRain([
      { date: '2026-11-20', rainMm: 3.2 },
      { date: '2026-11-21', rainMm: 1.5 },
      { date: '2026-11-22', rainMm: 0 }
    ])).toEqual([3.2, 4.7, 4.7]);
  });

  it('mantem lacuna quando nao ha leitura no dia', () => {
    expect(cumulativeRain([
      { date: '2026-11-20', rainMm: 2 },
      { date: '2026-11-21', rainMm: null },
      { date: '2026-11-22', rainMm: 1.25 }
    ])).toEqual([2, null, 3.3]);
  });
});
