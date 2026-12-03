import { Cell, Pie, PieChart, Tooltip } from 'recharts';
import { useI18n } from '../i18n/useI18n';
import { FUEL_META, type DailyEnergyReport, type FuelType } from '../types/api';

const FUEL_ORDER: FuelType[] = [
  'WIND',
  'SOLAR',
  'NUCLEAR',
  'HYDRO',
  'BIOMASS',
  'GAS',
  'COAL',
  'IMPORTS',
  'OTHER',
];

interface DayEnergyDonutProps {
  day: DailyEnergyReport;
}

export function DayEnergyDonut({ day }: DayEnergyDonutProps) {
  const { t } = useI18n();
  const pieData = FUEL_ORDER.map((fuel) => ({
    fuel,
    name: t.fuels.names[fuel],
    value: Number((day.averageshares[fuel] ?? 0).toFixed(2)),
    color: FUEL_META[fuel].color,
  })).filter((entry) => entry.value > 0);

  return (
    <div className="chart-box-compact">
      {day.slotscount === 0 ? (
        <p className="slots-label">{t.energyMix.noSlotsForDay}</p>
      ) : (
        <PieChart width={98} height={98}>
          <Pie
            data={pieData}
            dataKey="value"
            nameKey="name"
            cx="50%"
            cy="50%"
            outerRadius={44}
            innerRadius={21}
            paddingAngle={1}
          >
            {pieData.map((entry) => (
              <Cell key={entry.fuel} fill={entry.color} />
            ))}
          </Pie>
          <Tooltip formatter={(value) => `${Number(value ?? 0).toFixed(2)}%`} />
        </PieChart>
      )}
    </div>
  );
}

export function EnergySourcesLegend() {
  const { t } = useI18n();

  return (
    <div className="filters legend-row">
      {FUEL_ORDER.map((fuel) => (
        <span key={fuel} className="legend-item">
          <span className="legend-swatch" style={{ backgroundColor: FUEL_META[fuel].color }} />
          {t.fuels.names[fuel]}
        </span>
      ))}
    </div>
  );
}
