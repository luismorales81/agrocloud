import React from 'react';
import PantallaAyudaModulo, { SeccionAyuda } from '../../../components/ayuda/PantallaAyudaModulo';

const periodo = (
  <p>
    La postura es continua y se sigue por lote y por edad. El período de la barra junta producción,
    consumo y venta de huevos. Cerrado, no se cargan movimientos nuevos.
  </p>
);

const secciones: SeccionAyuda[] = [
  {
    id: 'general',
    titulo: 'General',
    icono: '🥚',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Para qué sirve Avícola huevos</h3>
        <p>
          Registra el lote de postura, los huevos del día y la venta. El huevo producido y el huevo
          vendido son dos registros. La edad del lote sale de su fecha de ingreso.
        </p>
        {periodo}
        <ol className="list-decimal pl-5 space-y-1">
          <li>Establecimientos y razas o líneas.</li>
          <li>Insumos de alimento.</li>
          <li>Alta del lote de postura con su composición.</li>
          <li>Producción diaria en el calendario y venta cuando sale.</li>
        </ol>
      </>
    ),
  },
  {
    id: 'calendario',
    titulo: 'Calendario',
    icono: '📅',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Avícola huevos → Calendario</h3>
        <p>
          El día del lote lleva la postura y el consumo. Confirmarlo guarda la producción de esa fecha.
          No cargues la misma postura como venta: la venta tiene precio y cliente, y descuenta stock
          de huevo. Un día ya confirmado se corrige, no se duplica.
        </p>
      </>
    ),
  },
  {
    id: 'resumen',
    titulo: 'Resumen',
    icono: '📊',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Avícola huevos → Resumen</h3>
        <p>
          Aves, edad, huevos del período y lo vendido. Si la postura no aparece, falta el día en el
          calendario. El resumen no se edita.
        </p>
      </>
    ),
  },
  {
    id: 'establecimientos',
    titulo: 'Establecimientos',
    icono: '🏚️',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Avícola huevos → Establecimientos</h3>
        <p>
          Galpones de postura y su ubicación. El lote vive en uno de estos galpones. El mapa usa esa
          ubicación. No repitas la dirección en cada lote.
        </p>
      </>
    ),
  },
  {
    id: 'razas',
    titulo: 'Razas',
    icono: '🐤',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Avícola huevos → Razas / líneas</h3>
        <p>
          Líneas de ponedoras. El lote puede componer más de una. La producción se carga al lote, no
          a cada línea por separado, salvo que realmente sean lotes distintos en galpones distintos.
        </p>
      </>
    ),
  },
  {
    id: 'lotes',
    titulo: 'Lotes de postura',
    icono: '📋',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Avícola huevos → Lotes de postura</h3>
        <p>
          Fecha de ingreso, galpón, aves y composición. Las bajas actualizan las aves vivas. El detalle
          muestra la curva de postura del período. La venta de huevos no baja la cantidad de aves.
        </p>
      </>
    ),
  },
  {
    id: 'insumos',
    titulo: 'Insumos',
    icono: '📦',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Avícola huevos → Insumos</h3>
        <p>
          Alimento de las ponedoras. El consumo del día descuenta stock. Sin precio, el costo no entra
          a finanzas. No des de alta el mismo alimento dos veces.
        </p>
      </>
    ),
  },
  {
    id: 'finanzas',
    titulo: 'Finanzas',
    icono: '💰',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Avícola huevos → Finanzas</h3>
        <p>
          Ingreso por venta de huevos y egreso del alimento del período. La venta sin precio no suma
          ingreso. El período cerrado no acepta comprobantes nuevos.
        </p>
      </>
    ),
  },
  {
    id: 'reportes',
    titulo: 'Reportes',
    icono: '📈',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Avícola huevos → Reportes</h3>
        <p>
          Postura, venta y consumo por lote y por edad. Compara producido contra vendido. La diferencia
          es stock o merma, no un error para borrar. Se corrige el día que estuvo mal cargado.
        </p>
      </>
    ),
  },
  {
    id: 'periodos',
    titulo: 'Períodos',
    icono: '🗓️',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Avícola huevos → Períodos de gestión</h3>
        <p>
          Cierra el mes cuando la postura y las ventas ya se informaron. El lote de aves sigue: el
          cierre solo traba la carga de ese período.
        </p>
      </>
    ),
  },
];

const AyudaAvicolaHuevosScreen: React.FC = () => (
  <PantallaAyudaModulo
    titulo="Ayuda de Avícola huevos"
    bajada="Guía del lote de postura, la producción diaria y la venta de huevos."
    secciones={secciones}
  />
);

export default AyudaAvicolaHuevosScreen;
