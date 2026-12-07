import { useState } from "react";
import { useApp } from "../../context/AppContext.jsx";
import { catalogApi } from "../../api/catalogApi.js";
import { formatPrice } from "../../data/prices.js";
export default function PriceTiersAdmin() {
  const { data, performAdmin } = useApp();
  const [draftPrices, setDraftPrices] = useState({});
  async function savePrice(tier) {
    const amount = Number(draftPrices[tier.code] ?? tier.amount);
    if (!Number.isSafeInteger(amount) || amount < 1) return;
    const result = await performAdmin(
      () => catalogApi.updatePriceTier(tier.code, amount),
      "Nivel de precio actualizado.",
    );
    if (result)
      setDraftPrices((current) => ({ ...current, [tier.code]: amount }));
  }
  return (
    <>
      <h1>Niveles de precio</h1>
      <p className="text-secondary">
        Un cambio global actualiza todos los videojuegos que usan ese nivel. Los
        pedidos históricos no cambian.
      </p>
      <div className="row g-3">
        {data.priceTiers.map((tier) => (
          <div className="col-12 col-md-4" key={tier.code}>
            <div className="panel">
              <h2 className="h5">{tier.code}</h2>
              <p>{formatPrice(tier.amount)}</p>
              <label className="form-label">
                Nuevo valor CLP
                <input
                  className="form-control"
                  type="number"
                  min="1"
                  value={draftPrices[tier.code] ?? tier.amount}
                  onChange={(changeEvent) =>
                    setDraftPrices((current) => ({
                      ...current,
                      [tier.code]: changeEvent.target.value,
                    }))
                  }
                />
              </label>
              <button
                className="btn btn-primary"
                onClick={() => savePrice(tier)}
              >
                Guardar precio
              </button>
            </div>
          </div>
        ))}
      </div>
    </>
  );
}
