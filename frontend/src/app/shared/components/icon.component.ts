import { Component, input } from '@angular/core';

/** Cada ícone é uma lista de geometrias {tag, attrs}. Lucide outline, traço 2px. */
type Geo = { t: 'path' | 'circle' | 'rect'; d?: string; cx?: number; cy?: number; r?: number; x?: number; y?: number; w?: number; h?: number; rx?: number };

const I: Record<string, Geo[]> = {
  'layout-dashboard': [
    { t:'rect',x:3,y:3,w:7,h:9,rx:1 },{ t:'rect',x:14,y:3,w:7,h:5,rx:1 },
    { t:'rect',x:14,y:12,w:7,h:9,rx:1 },{ t:'rect',x:3,y:16,w:7,h:5,rx:1 }],
  'house': [{ t:'path',d:'m3 10 9-7 9 7v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z' },{ t:'path',d:'M9 22v-7h6v7' }],
  'map': [{ t:'path',d:'m3 6 6-3 6 3 6-3v15l-6 3-6-3-6 3z' },{ t:'path',d:'M9 3v15M15 6v15' }],
  'sprout': [{ t:'path',d:'M7 20h10' },{ t:'path',d:'M10 20c0-4 2-6 6-7-1-4-4-6-8-6 0 4 1 7 4 9' },{ t:'path',d:'M12 13c-3 0-5 1-7 3' }],
  'cloud-sun': [
    { t:'circle',cx:8,cy:8,r:3 },
    { t:'path',d:'M8 2v1M8 13v1M2 8h1M13 8h1M3.8 3.8l.7.7M11.5 11.5l.7.7M3.8 12.2l.7-.7M11.5 4.5l.7-.7' },
    { t:'path',d:'M17.5 19a4.5 4.5 0 0 0 0-9 6 6 0 0 0-11 2' }],
  'cloud-rain': [{ t:'path',d:'M20 16.6A5 5 0 0 0 18 7h-1.3A7 7 0 1 0 4 14.1' },{ t:'path',d:'m16 13-2 5M12 13l-2 5M8 13l-2 5' }],
  'thermometer': [{ t:'path',d:'M14 14.76V4a2 2 0 0 0-4 0v10.76a4 4 0 1 0 4 0z' }],
  'droplets': [
    { t:'path',d:'M7 16.3c2.2 0 4-1.83 4-4.05 0-1.16-.57-2.26-1.71-3.19S7 6.3 7 6.3s-2.29 2.56-3.29 3.76C2.57 11.2 2 12.3 2 13.25 2 15.47 3.8 17.3 6 17.3' },
    { t:'path',d:'M17 16.3c2.2 0 4-1.83 4-4.05 0-1.16-.57-2.26-1.71-3.19S17 6.3 17 6.3s-2.29 2.56-3.29 3.76c-1.14 1.14-1.71 2.24-1.71 3.19 0 2.22 1.8 4.05 4 4.05' }],
  'chart-no-axes-combined': [
    { t:'path',d:'M12 16V4M9 4h6' },{ t:'path',d:'M4 20h16' },
    { t:'rect',x:3,y:12,w:4,h:8,rx:1 },{ t:'rect',x:9,y:8,w:4,h:12,rx:1 },{ t:'rect',x:15,y:14,w:4,h:6,rx:1 }],
  'bell': [{ t:'path',d:'M6 8a6 6 0 0 1 12 0c0 7 3 7 3 9H3c0-2 3-2 3-9' },{ t:'path',d:'M10 21h4' }],
  'sprout-check': [{ t:'path',d:'M7 20h10' },{ t:'path',d:'M10 20c0-4 2-6 6-7-1-4-4-6-8-6 0 4 1 7 4 9' }],
  'users': [{ t:'path',d:'M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2' },{ t:'circle',cx:9,cy:7,r:4 },{ t:'path',d:'M22 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75' }],
  'settings': [{ t:'circle',cx:12,cy:12,r:3 },{ t:'path',d:'M19.4 15a1.7 1.7 0 0 0 .34 1.87l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.7 1.7 0 0 0-1.87-.34 1.7 1.7 0 0 0-1 1.56V21a2 2 0 1 1-4 0v-.09A1.7 1.7 0 0 0 9 19.4a1.7 1.7 0 0 0-1.87.34l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06A1.7 1.7 0 0 0 4.6 15a1.7 1.7 0 0 0-1.56-1H3a2 2 0 1 1 0-4h.09A1.7 1.7 0 0 0 4.6 9a1.7 1.7 0 0 0-.34-1.87l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06A1.7 1.7 0 0 0 9 4.6a1.7 1.7 0 0 0 1-1.56V3a2 2 0 1 1 4 0v.09A1.7 1.7 0 0 0 15 4.6a1.7 1.7 0 0 0 1.87-.34l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06A1.7 1.7 0 0 0 19.4 9v.01A1.7 1.7 0 0 0 21 10h.09a2 2 0 1 1 0 4H21a1.7 1.7 0 0 0-1.6 1z' }],
  'map-pin': [{ t:'path',d:'M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0z' },{ t:'circle',cx:12,cy:10,r:3 }],
  'calendar-days': [{ t:'rect',x:3,y:4,w:18,h:18,rx:2 },{ t:'path',d:'M16 2v4M8 2v4M3 10h18' },{ t:'path',d:'M8 14h.01M12 14h.01M16 14h.01M8 18h.01M12 18h.01' }],
  'history': [{ t:'path',d:'M3 12a9 9 0 1 0 3-6.7L3 8' },{ t:'path',d:'M3 3v5h5' },{ t:'path',d:'M12 7v5l4 2' }],
  'circle-help': [{ t:'circle',cx:12,cy:12,r:10 },{ t:'path',d:'M9.1 9a3 3 0 0 1 5.8 1c0 2-3 3-3 3' },{ t:'path',d:'M12 17h.01' }],
  'search': [{ t:'circle',cx:11,cy:11,r:8 },{ t:'path',d:'m21 21-4.3-4.3' }],
  'plus': [{ t:'path',d:'M12 5v14M5 12h14' }],
  'pencil': [{ t:'path',d:'M17 3a2.8 2.8 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5z' }],
  'trash-2': [{ t:'path',d:'M3 6h18M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6' }],
  'check-circle': [{ t:'circle',cx:12,cy:12,r:10 },{ t:'path',d:'m9 12 2 2 4-4' }],
  'alert-triangle': [{ t:'path',d:'m10.3 3.9-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.7-3.1l-8-14a2 2 0 0 0-3.4 0z' },{ t:'path',d:'M12 9v4M12 17h.01' }],
  'circle-x': [{ t:'circle',cx:12,cy:12,r:10 },{ t:'path',d:'m15 9-6 6M9 9l6 6' }],
  'log-out': [{ t:'path',d:'M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4' },{ t:'path',d:'m16 17 5-5-5-5M21 12H9' }],
  'arrow-right': [{ t:'path',d:'M5 12h14M13 6l6 6-6 6' }],
  'play': [{ t:'path',d:'m6 4 14 8-14 8z' }],
  'menu': [{ t:'path',d:'M4 6h16M4 12h16M4 18h16' }],
  'x': [{ t:'path',d:'M18 6 6 18M6 6l12 12' }],
  'sun': [{ t:'circle',cx:12,cy:12,r:4 },{ t:'path',d:'M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4' }]
};

@Component({
  selector: 'ap-icon',
  standalone: true,
  template: `
    <svg [attr.width]="size()" [attr.height]="size()" viewBox="0 0 24 24"
         fill="none" stroke="currentColor" stroke-width="2"
         stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
      @for (g of shapes(); track $index) {
        @switch (g.t) {
          @case ('path') { <path [attr.d]="g.d" /> }
          @case ('circle') { <circle [attr.cx]="g.cx" [attr.cy]="g.cy" [attr.r]="g.r" /> }
          @case ('rect') { <rect [attr.x]="g.x" [attr.y]="g.y" [attr.width]="g.w" [attr.height]="g.h" [attr.rx]="g.rx" /> }
        }
      }
    </svg>
  `,
  styles: [':host { display: inline-flex; align-items: center; justify-content: center; line-height: 0; }']
})
export class IconComponent {
  name = input.required<string>();
  size = input<number>(18);
  shapes(): Geo[] { return I[this.name()] ?? I['circle-help']; }
}
