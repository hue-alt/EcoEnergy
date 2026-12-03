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
  return (
    <div>
      <h3>Chargers</h3>
      {chargers.length === 0 ? (
        <p>No chargers available.</p>
      ) : (
        <div role="group" aria-label="Available EV chargers">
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
                  {isSelected ? ' [Selected]' : ''}
                </button>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
