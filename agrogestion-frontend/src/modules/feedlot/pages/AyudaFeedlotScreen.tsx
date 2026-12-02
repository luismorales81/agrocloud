import React from 'react';
import PantallaAyudaModulo, { SeccionAyuda } from '../../../components/ayuda/PantallaAyudaModulo';

const periodo = (
  <p>
    El período de la barra agrupa consumos, pesadas, faenas y el resultado del ciclo de engorde
    (90 a 180 días por lote). Cerrado, las pantallas quedan en solo lectura.
  </p>
);

const secciones: SeccionAyuda[] = [
  {
    id: 'general',
    titulo: 'General',
    icono: '🐄',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Para qué sirve Feedlot</h3>
        <p>
          Sigue cada tropa desde el ingreso al corral hasta la faena: cabezas, dieta, sanidad de manga
          y el costo por kilo ganado. La caravana identifica al animal. El lote agrupa la tropa.
        </p>
        {periodo}
        <ol className="list-decimal pl-5 space-y-1">
          <li>Establecimientos y corrales, y los catálogos de raza y causa.</li>
          <li>Insumos y dietas, con precio, antes del primer consumo.</li>
          <li>Alta del lote de engorde con las cabezas de ingreso.</li>
          <li>Sesión de manga cuando hay que leer el bastón o cargar un evento.</li>
        </ol>
      </>
    ),
  },
  {
    id: 'panel',
    titulo: 'Panel',
    icono: '📊',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Feedlot → Panel</h3>
        <p>
          Muestra lotes activos, cabezas y el avance del período. Los kilos y las muertes salen de las
          pesadas y de los eventos, no de un número escrito en el panel. Si no cierra, se revisa el lote
          o la sesión de manga.
        </p>
      </>
    ),
  },
  {
    id: 'lotes',
    titulo: 'Lotes de engorde',
    icono: '📋',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Feedlot → Lotes de engorde</h3>
        <p>
          El lote tiene corral, dieta, fecha de ingreso y cabezas. El detalle muestra animales, consumo
          y sanidad. Una muerte o una salida se carga como evento: no se resta la cabeza a mano, porque
          el closeout usa esos movimientos. La sanidad aplicada a todo el lote no reemplaza la sesión
          de manga cuando el tratamiento es por caravana.
        </p>
      </>
    ),
  },
  {
    id: 'manga',
    titulo: 'Sesión de manga',
    icono: '🏷️',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Feedlot → Sesión de manga</h3>
        <p>
          La sesión agrupa una pasada por la manga: lectura de caravanas, pesada, tratamiento o aparte.
          Se abre, se trabaja y se cierra. Cada animal leído queda en la sesión. No abras dos sesiones
          abiertas para el mismo corral: cerrá la primera. Lo que no se leyó no se inventa al final.
        </p>
      </>
    ),
  },
  {
    id: 'baston',
    titulo: 'Bastón',
    icono: '📡',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Feedlot → Lecturas del bastón</h3>
        <p>
          Acá se ve lo que leyó el bastón y el perfil de lectura. Una caravana que no coincide con un
          animal del lote queda para resolver: no se borra la lectura para forzar el número. El perfil
          dice cómo se interpreta el archivo. Cambiar el perfil no reescribe sesiones ya cerradas.
        </p>
      </>
    ),
  },
  {
    id: 'dietas',
    titulo: 'Dietas',
    icono: '🥣',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Feedlot → Dietas</h3>
        <p>
          La dieta del lote define la ración diaria. El consumo del período sale de esa ración por las
          cabezas del día. Sin precio de insumo, ese kilo no entra al costo. Ajustar la dieta vale para
          los días siguientes, no reescribe lo ya consumido.
        </p>
      </>
    ),
  },
  {
    id: 'calendario',
    titulo: 'Calendario',
    icono: '📅',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Feedlot → Calendario</h3>
        <p>
          Ordena consumos, pesadas y tareas del período. Confirmar el día registra el movimiento.
          Confirmarlo de nuevo no debe duplicar el consumo: si el día ya está cerrado, se corrige el
          registro, no se carga otro igual.
        </p>
      </>
    ),
  },
  {
    id: 'establecimientos',
    titulo: 'Corrales',
    icono: '🏚️',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Feedlot → Establecimientos y corrales</h3>
        <p>
          El establecimiento y sus corrales son el lugar físico del lote. El mapa usa esa ubicación.
          Un lote apunta a un corral de esta lista. No escribas el corral solo en el nombre del lote.
        </p>
      </>
    ),
  },
  {
    id: 'catalogos',
    titulo: 'Catálogos',
    icono: '📚',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Feedlot → Catálogos</h3>
        <p>
          Razas, causas de muerte, tipos de evento y el método de closeout. El método define si las
          muertes entran en el denominador del costo por kilo. Se elige una vez y se mantiene en el
          período: cambiarlo a mitad de camino cambia el resultado, no los kilos cargados.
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
        <h3 className="text-xl font-semibold">Feedlot → Insumos</h3>
        <p>
          Granos y núcleos del feedlot, con stock y precio. El consumo de la dieta descuenta stock.
          Reponer es un ingreso de stock, no una dieta nueva. El mismo producto no se duplica con otro nombre.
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
        <h3 className="text-xl font-semibold">Feedlot → Finanzas</h3>
        <p>
          Costo de alimento, sanidad e ingreso de faena del período. El closeout explica el costo por
          kilo según el método elegido. Si falta un precio, el margen queda incompleto y se completa
          en Insumos. Con el período cerrado no se agregan movimientos.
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
        <h3 className="text-xl font-semibold">Feedlot → Reportes</h3>
        <p>
          Cabezas, ganancia, mortandad y resultado por lote en el período. Salen de ingresos, eventos
          de manga y consumos. No se ajusta el reporte para que «cierre» con la planilla de la oficina:
          se corrige el evento que falta.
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
        <h3 className="text-xl font-semibold">Feedlot → Períodos de gestión</h3>
        <p>
          Abre el período en el que se van a confirmar consumos y faenas, y lo cierra cuando el
          resultado ya se informó. El lote puede seguir su ciclo de engorde; el período solo ordena
          qué queda editable.
        </p>
      </>
    ),
  },
];

const AyudaFeedlotScreen: React.FC = () => (
  <PantallaAyudaModulo
    titulo="Ayuda de Feedlot"
    bajada="Guía del lote de engorde, la manga y el resultado del período."
    secciones={secciones}
  />
);

export default AyudaFeedlotScreen;
