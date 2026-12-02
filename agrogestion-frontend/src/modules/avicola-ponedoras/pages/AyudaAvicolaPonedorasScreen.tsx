import React from 'react';
import PantallaAyudaModulo, { SeccionAyuda } from '../../../components/ayuda/PantallaAyudaModulo';

const periodo = (
  <p>
    La postura de este módulo se sigue por galpón. El período de la barra consolida producción,
    consumo y ventas. Cerrado, no se cargan movimientos nuevos.
  </p>
);

const secciones: SeccionAyuda[] = [
  {
    id: 'general',
    titulo: 'General',
    icono: '🥚',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Para qué sirve Avícola ponedoras</h3>
        <p>
          Es el seguimiento por galpón de ponedoras: raza, aves del galpón y la producción que se
          ve en el calendario. No reemplaza al módulo de huevos si la empresa trabaja por lote de
          postura con composición de razas. Cada empresa usa el módulo que tiene habilitado.
        </p>
        {periodo}
        <ol className="list-decimal pl-5 space-y-1">
          <li>Razas.</li>
          <li>Galpones, con sus aves.</li>
          <li>Producción del día en el calendario.</li>
          <li>Finanzas del período cuando hay venta o costo para imputar.</li>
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
        <h3 className="text-xl font-semibold">Avícola ponedoras → Calendario</h3>
        <p>
          El día del galpón registra la postura. Confirmarlo guarda esa fecha. No se vuelve a cargar
          el mismo día para sumar: se corrige el registro. La venta no se anota como una segunda
          postura.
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
        <h3 className="text-xl font-semibold">Avícola ponedoras → Resumen</h3>
        <p>
          Aves y producción del período, leídas de los galpones y del calendario. Si un galpón no
          aparece, falta darlo de alta. El resumen no crea galpones.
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
        <h3 className="text-xl font-semibold">Avícola ponedoras → Razas</h3>
        <p>
          Líneas que después se asignan al galpón. Desactivar una raza no borra los galpones que ya
          la usaron: deja de ofrecerse en altas nuevas.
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
        <h3 className="text-xl font-semibold">Avícola ponedoras → Galpones</h3>
        <p>
          Cada galpón tiene raza y cantidad de aves. El detalle muestra la producción. Una baja de
          aves se registra en el galpón. No abras un segundo galpón para el mismo tinglado solo para
          anotar otro día de postura.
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
        <h3 className="text-xl font-semibold">Avícola ponedoras → Finanzas</h3>
        <p>
          Resultado del período para este módulo. Los movimientos respetan el período de la barra.
          Cerrado, se consulta y no se agrega. Si el costo de alimento vive en otro módulo de la
          empresa, no lo dupliques acá.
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
        <h3 className="text-xl font-semibold">Avícola ponedoras → Períodos de gestión</h3>
        <p>
          Abre el período antes de cargar la postura del mes y cerralo cuando ese mes ya se informó.
          El galpón sigue existiendo en el período siguiente.
        </p>
      </>
    ),
  },
];

const AyudaAvicolaPonedorasScreen: React.FC = () => (
  <PantallaAyudaModulo
    titulo="Ayuda de Avícola ponedoras"
    bajada="Guía del galpón de ponedoras y de la producción del período."
    secciones={secciones}
  />
);

export default AyudaAvicolaPonedorasScreen;
