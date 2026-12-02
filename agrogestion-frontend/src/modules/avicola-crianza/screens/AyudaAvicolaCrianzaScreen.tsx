import React from 'react';
import PantallaAyudaModulo, { SeccionAyuda } from '../../../components/ayuda/PantallaAyudaModulo';

const periodo = (
  <p>
    El período de la barra agrupa consumos, mortalidad y el resultado de la crianza. Cerrado, no se
    cargan movimientos nuevos de ese período. El lote sigue teniendo su propia edad y su composición.
  </p>
);

const secciones: SeccionAyuda[] = [
  {
    id: 'general',
    titulo: 'General',
    icono: '🐣',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Para qué sirve Avícola crianza</h3>
        <p>
          Sigue el lote de pollitos desde el ingreso al galpón hasta el fin de la crianza: aves,
          raza o mezcla de razas, consumo y bajas. La edad del lote sale de la fecha de ingreso,
          no de un número que se actualiza a mano cada semana.
        </p>
        {periodo}
        <ol className="list-decimal pl-5 space-y-1">
          <li>Galpones y razas.</li>
          <li>Insumos de alimento, con precio.</li>
          <li>Alta del lote con la cantidad y la composición de razas.</li>
          <li>Consumo y bajas del día en el calendario o en el lote.</li>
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
        <h3 className="text-xl font-semibold">Avícola crianza → Calendario</h3>
        <p>
          Muestra los días del período y lo que corresponde registrar: consumo y novedades del lote.
          Confirmar el día deja el movimiento. No confirmes el mismo día dos veces para sumar alimento:
          corregí el registro del día.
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
        <h3 className="text-xl font-semibold">Avícola crianza → Resumen</h3>
        <p>
          Aves vivas, edad y consumo del período. Sale de los lotes y de sus movimientos. Si la
          cantidad no cierra, se revisa la baja o el ingreso, no el resumen.
        </p>
      </>
    ),
  },
  {
    id: 'galpones',
    titulo: 'Galpones',
    icono: '🏚️',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Avícola crianza → Galpones</h3>
        <p>
          El galpón es el lugar del lote. La ubicación en el mapa es la del establecimiento, y de ahí
          sale el contexto climático. Un lote apunta a un galpón de esta lista. No hace falta repetir
          la dirección en cada lote.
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
        <h3 className="text-xl font-semibold">Avícola crianza → Razas</h3>
        <p>
          El catálogo de líneas genéticas. Un lote puede mezclar razas: la composición dice cuántas
          aves hay de cada una. Cambiar el nombre de la raza no parte el lote. Si entró otra línea,
          se actualiza la composición, no se crea un lote paralelo para la misma cama.
        </p>
      </>
    ),
  },
  {
    id: 'lotes',
    titulo: 'Lotes',
    icono: '📋',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Avícola crianza → Lotes</h3>
        <p>
          El lote tiene fecha de ingreso, galpón, cantidad y composición de razas. Las bajas bajan la
          cantidad viva. El detalle muestra la evolución. No edites la cantidad para anotar una muerte
          sin evento: el reporte de mortalidad usa el evento.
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
        <h3 className="text-xl font-semibold">Avícola crianza → Insumos</h3>
        <p>
          Alimento y lo que se descuenta con el consumo. Sin precio, el costo del día no entra a
          finanzas. El stock baja al confirmar el consumo. Reponer es un ingreso, no un lote nuevo.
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
        <h3 className="text-xl font-semibold">Avícola crianza → Finanzas</h3>
        <p>
          Costo de alimento y otros egresos del período, y el ingreso si ya hubo venta de aves.
          Con el período cerrado no se agregan movimientos. Un insumo sin precio deja el margen incompleto.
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
        <h3 className="text-xl font-semibold">Avícola crianza → Reportes</h3>
        <p>
          Mortalidad, consumo y resultado por lote en el período. Salen de los eventos del lote.
          La edad que muestran es la calculada desde el ingreso.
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
        <h3 className="text-xl font-semibold">Avícola crianza → Períodos de gestión</h3>
        <p>
          Abre y cierra el período de la barra. Cerrarlo no borra el lote: solo impide seguir
          cargando consumos de ese período.
        </p>
      </>
    ),
  },
];

const AyudaAvicolaCrianzaScreen: React.FC = () => (
  <PantallaAyudaModulo
    titulo="Ayuda de Avícola crianza"
    bajada="Guía del lote de crianza, el galpón y el consumo del período."
    secciones={secciones}
  />
);

export default AyudaAvicolaCrianzaScreen;
