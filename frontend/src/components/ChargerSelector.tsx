import { useI18n } from '../i18n/useI18n';
import type { ChargerData } from '../types/api';

interface ChargerSelectorProps {
  chargers: ChargerData[];
  selectedChargerId: number | null;
  onSelectCharger: (chargerId: number) => void;
}

export function ChargerSelector({
  chargers,
  selectedChargerId,
  onSelectCharger,
}: ChargerSelectorProps) {
  const { t } = useI18n();

  return (
    <div>
      <h3>{t.bookings.chargersTitle}</h3>
      {chargers.length === 0 ? (
        <p>{t.bookings.noChargers}</p>
      ) : (
        <div role="group" aria-label={t.bookings.chargersGroupLabel}>
          {chargers.map((charger) => {
            const isSelected = charger.id === selectedChargerId;
            return (
              <div key={charger.id}>
                <button
                  type="button"
                  aria-pressed={isSelected}
                  onClick={() => onSelectCharger(charger.id)}
                >
                  <strong>{charger.code}</strong> — {charger.name} ({charger.location},{' '}
                  {charger.powerKw} kW, {charger.connectorType})
                  {isSelected ? ` [${t.bookings.selectedBadge}]` : ''}
                </button>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
