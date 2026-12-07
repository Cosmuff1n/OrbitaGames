import { Link } from "react-router-dom";
import { SectionTitle } from "../components/Ui.jsx";
export default function About() {
  return (
    <>
      <SectionTitle
        title="Videojuegos para todas las aventuras"
        subtitle="Órbita Games es una tienda de videojuegos con ventas simuladas."
      />
      <div className="row g-4">
        <div className="col-12 col-md-7">
          <div className="panel">
            <h2 className="h4">Nuestra propuesta</h2>
            <p>
              Una tienda de videojuegos físicos con catálogo, disponibilidad,
              niveles de precio y compras simuladas. Nuestro catálogo permite
              explorar, filtrar, comparar precios y realizar un proceso de
              compra simulado.
            </p>
            <p className="text-secondary">
              El sistema está desarrollado con React, Bootstrap y JavaScript.
              Los pagos, el registro y los pedidos no corresponden a operaciones
              comerciales reales.
            </p>
            <Link to="/productos" className="btn btn-primary">
              Explorar catálogo
            </Link>
          </div>
        </div>
        <div className="col-12 col-md-5">
          <div className="panel">
            <h2 className="h4">Qué aprenderás aquí</h2>
            <ul>
              <li>✓ Componentes y propiedades React</li>
              <li>✓ Estado compartido con Context</li>
              <li>✓ CRUD y persistencia SQLite</li>
              <li>✓ Navegación y formularios validados</li>
              <li>✓ Reservas, autorización y flujos de compra</li>
            </ul>
          </div>
        </div>
      </div>
    </>
  );
}
