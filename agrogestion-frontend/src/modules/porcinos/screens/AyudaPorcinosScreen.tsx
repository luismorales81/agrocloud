import React from 'react';
import PantallaAyudaModulo, { SeccionAyuda } from '../../../components/ayuda/PantallaAyudaModulo';

const periodo = (
  <p>
    La reproducción sigue aunque cambie el mes. El período de la barra superior agrupa recría, ventas,
    alimentación y reportes. Si está cerrado, esas pantallas quedan en solo lectura.
  </p>
);

const secciones: SeccionAyuda[] = [
  {
    id: 'general',
    titulo: 'General',
    icono: '🐷',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Para qué sirve Porcinos</h3>
        <p>
          Sigue a la madre desde el servicio hasta el destete, y al lote de engorde desde el ingreso
          hasta la venta. El estado de la madre cambia por el evento (servicio, parto, destete), no
          por una nota en observaciones.
        </p>
        {periodo}
        <h4 className="font-semibold">Puesta en marcha</h4>
        <ol className="list-decimal pl-5 space-y-1">
          <li>Porcinos → Catálogos: razas, motivos y parámetros que usan las pantallas.</li>
          <li>Porcinos → Establecimientos: dónde están las madres y los lotes.</li>
          <li>Porcinos → Insumos y Dietas, antes de confirmar consumos.</li>
          <li>Porcinos → Reproducción: alta de madres y primer servicio.</li>
          <li>Porcinos → Lotes de engorde cuando hay destete para ingresar.</li>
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
        <h3 className="text-xl font-semibold">Porcinos → Panel</h3>
        <p>
          Resume madres en cada etapa, lotes activos y alertas del período. Los números salen de los
          registros de reproducción, sanidad y alimentación. No se cargan animales en el panel: si un
          total no cierra, se corrige en la pantalla de origen.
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
        <h3 className="text-xl font-semibold">Porcinos → Calendario</h3>
        <p>
          Muestra partos previstos, destetes y tareas de alimentación del período. Confirmar el
          consumo del día registra la ración y descuenta stock. No confirmes dos veces el mismo día
          para el mismo lote: el sistema ya imputó ese consumo.
        </p>
      </>
    ),
  },
  {
    id: 'reproduccion',
    titulo: 'Reproducción',
    icono: '💗',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Porcinos → Reproducción</h3>
        <p>
          Acá viven madres, servicios, gestación, partos y destetes. Un servicio pasa la madre a
          gestación. El parto abre la lactancia y registra nacidos. El destete cierra la lactancia y
          deja los lechones listos para un lote de engorde. No hace falta anotar el estado nuevo en
          un comentario: lo define el evento que cargaste.
        </p>
        <p>
          Una madre dada de baja no vuelve al ciclo. La muerte o el descarte se registran con motivo,
          y dejan de ofrecerla para un servicio nuevo.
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
        <h3 className="text-xl font-semibold">Porcinos → Lotes de engorde</h3>
        <p>
          El lote agrupa animales de recría o engorde, con cantidad, dieta y ubicación. El ingreso
          sale del destete o de una compra. Las muertes bajan la cantidad. No edites la cantidad a
          mano para «corregir» una muerte: cargá el evento, porque el reporte y el costo usan ese
          movimiento.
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
        <h3 className="text-xl font-semibold">Porcinos → Dietas</h3>
        <p>
          La dieta dice cuánto come cada etapa y con qué fórmula. El consumo diario propuesto sale de
          la cantidad de animales por la ración. Si un insumo no tiene precio, ese componente no entra
          al costo del día. Cambiar la fórmula no reescribe los consumos ya confirmados.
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
        <h3 className="text-xl font-semibold">Porcinos → Insumos</h3>
        <p>
          Granos, núcleos y el resto del alimento, con stock y precio. Al confirmar el consumo, el
          stock baja. Un déficit queda visible para reponer: no borres el consumo para disimular la
          falta. El mismo insumo no se da de alta dos veces.
        </p>
      </>
    ),
  },
  {
    id: 'sanidad',
    titulo: 'Sanidad',
    icono: '💉',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Porcinos → Sanidad</h3>
        <p>
          Vacunas, tratamientos y eventos sanitarios de madres o lotes. Cada evento queda en el
          historial del animal o del lote. No alcanza con escribirlo en una observación del servicio.
          El insumo sanitario, si se descuenta, sale del stock de insumos.
        </p>
      </>
    ),
  },
  {
    id: 'ventas',
    titulo: 'Ventas',
    icono: '💵',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Porcinos → Ventas</h3>
        <p>
          La venta saca animales del lote y genera el ingreso del período. La cantidad vendida no
          puede superar la disponible. Después de vender no vuelvas a bajar la cantidad del lote a
          mano: la venta ya lo hizo. Faena y venta usan el mismo criterio de stock.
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
        <h3 className="text-xl font-semibold">Porcinos → Finanzas</h3>
        <p>
          Junta el costo del alimento confirmado, la sanidad y los ingresos de venta del período.
          Si una ración no tiene precio, el margen de ese día queda incompleto: se completa el precio
          del insumo, no un número suelto en finanzas. Con el período cerrado no se agregan movimientos.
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
        <h3 className="text-xl font-semibold">Porcinos → Establecimientos</h3>
        <p>
          Galpones, salas y la ubicación en el mapa. La madre y el lote apuntan a un lugar de esta
          lista. El clima y la ubicación salen del establecimiento, no de un texto libre en cada animal.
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
        <h3 className="text-xl font-semibold">Porcinos → Catálogos</h3>
        <p>
          Razas, tipos de servicio, motivos de baja, parámetros productivos y económicos. Las pantallas
          de reproducción y de lotes leen estos catálogos. Dar de baja un ítem no borra los eventos
          viejos: deja de ofrecerse para cargas nuevas.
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
        <h3 className="text-xl font-semibold">Porcinos → Reportes</h3>
        <p>
          Productivos y económicos del período: partos, destetes, conversión y margen. Salen de los
          eventos ya cargados. Si un número no cierra, se revisa el parto, el consumo o la venta, no
          se reescribe el reporte.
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
        <h3 className="text-xl font-semibold">Porcinos → Períodos de gestión</h3>
        <p>
          Abre y cierra el período que usa la barra superior. La reproducción histórica sigue
          consultable. Cerrar el período evita confirmar consumos o ventas sobre un mes ya informado.
        </p>
      </>
    ),
  },
];

const AyudaPorcinosScreen: React.FC = () => (
  <PantallaAyudaModulo
    titulo="Ayuda de Porcinos"
    bajada="Guía de la reproducción, el engorde y el resto de pantallas del menú actual."
    secciones={secciones}
  />
);

export default AyudaPorcinosScreen;
