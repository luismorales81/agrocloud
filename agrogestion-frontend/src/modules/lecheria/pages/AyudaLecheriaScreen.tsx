import React from 'react';
import PantallaAyudaModulo, { SeccionAyuda } from '../../../components/ayuda/PantallaAyudaModulo';

const periodo = (
  <p>
    La producción de leche es continua. El período de la barra junta ordeñes, ventas y el resultado.
    Cerrado, no se cargan ordeñes ni ventas nuevas de ese período.
  </p>
);

const secciones: SeccionAyuda[] = [
  {
    id: 'general',
    titulo: 'General',
    icono: '🥛',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Para qué sirve Lechería</h3>
        <p>
          Registra el rodeo, el ordeñe de cada día y la venta de leche. El litro producido y el litro
          vendido no se tipear dos veces: el ordeñe produce y la venta descuenta.
        </p>
        {periodo}
        <ol className="list-decimal pl-5 space-y-1">
          <li>Establecimientos y rodeos, y la ubicación en el mapa.</li>
          <li>Catálogos de raza y de motivos.</li>
          <li>Alta de animales.</li>
          <li>Ordeñe del día y, cuando sale el camión, la venta.</li>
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
        <h3 className="text-xl font-semibold">Lechería → Panel</h3>
        <p>
          Resume litros del período, animales en ordeñe y ventas. Si un día falta, se carga en Ordeñe.
          El panel no edita litros.
        </p>
      </>
    ),
  },
  {
    id: 'animales',
    titulo: 'Animales',
    icono: '🐄',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Lechería → Animales</h3>
        <p>
          Cada vaca tiene identificación, rodeo y estado. El detalle guarda la historia de ordeñe y
          los eventos. Una baja (venta, muerte o secado) se registra como evento. No se borra el
          animal para sacarlo del ordeñe de hoy: se cambia su estado, y los litros viejos siguen en el período.
        </p>
      </>
    ),
  },
  {
    id: 'ordene',
    titulo: 'Ordeñe',
    icono: '🥛',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Lechería → Ordeñe</h3>
        <p>
          El ordeñe del día carga litros por animal o por rodeo, según cómo esté armado el tambo.
          Ese registro es la producción. No lo copies después como una venta: la venta es otro paso,
          con su remito y su precio. Un día ya cargado se corrige, no se duplica.
        </p>
      </>
    ),
  },
  {
    id: 'ventas',
    titulo: 'Ventas de leche',
    icono: '💵',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Lechería → Ventas de leche</h3>
        <p>
          La venta registra litros entregados y precio. El ingreso de finanzas sale de acá. Los litros
          vendidos no tienen por qué igualar al ordeñe del mismo día (hay tanque y diferencia de
          medición). No ajustes el ordeñe para que coincida con la factura: dejá las dos cifras y la
          diferencia se ve en el reporte.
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
        <h3 className="text-xl font-semibold">Lechería → Finanzas</h3>
        <p>
          Ingreso por venta de leche y egresos del período. Sin precio en la venta, el ingreso no
          aparece. Con el período cerrado no se agregan comprobantes.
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
        <h3 className="text-xl font-semibold">Lechería → Establecimientos y rodeos</h3>
        <p>
          El tambo y sus rodeos. El animal pertenece a un rodeo de esta lista. La pantalla de mapa
          usa la ubicación del establecimiento para el clima y para ubicar el predio. No hace falta
          repetir la localidad en cada vaca.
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
        <h3 className="text-xl font-semibold">Lechería → Catálogos</h3>
        <p>
          Razas, estados del animal y motivos de baja. Las pantallas de alta leen estos valores.
          Desactivar un ítem no borra la historia de las vacas que ya lo usaron.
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
        <h3 className="text-xl font-semibold">Lechería → Reportes</h3>
        <p>
          Litros ordeñados, litros vendidos y resultado del período. Salen de Ordeñe y de Ventas.
          Sirven para ver la diferencia de tanque, no para reemplazar esos registros.
        </p>
      </>
    ),
  },
  {
    id: 'import',
    titulo: 'Control lechero',
    icono: '⬆️',
    contenido: (
      <>
        <h3 className="text-xl font-semibold">Lechería → Importar control lechero</h3>
        <p>
          Trae el archivo del control lechero oficial y lo asocia a los animales que ya existen.
          Una caravana que no está en el rodeo queda sin asignar: se da de alta el animal y se vuelve
          a importar, o se resuelve la fila. No se crea un animal duplicado porque el nombre vino distinto.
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
        <h3 className="text-xl font-semibold">Lechería → Períodos de gestión</h3>
        <p>
          El período ordena qué ordeñes y ventas se pueden seguir cargando. Cerrarlo deja el mes
          consultable y evita un ordeñe tardío sobre un resultado ya cerrado.
        </p>
      </>
    ),
  },
];

const AyudaLecheriaScreen: React.FC = () => (
  <PantallaAyudaModulo
    titulo="Ayuda de Lechería"
    bajada="Guía del rodeo, el ordeñe y la venta de leche."
    secciones={secciones}
  />
);

export default AyudaLecheriaScreen;
