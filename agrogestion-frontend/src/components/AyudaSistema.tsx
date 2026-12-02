import React from 'react';
import PantallaAyudaModulo, { SeccionAyuda } from './ayuda/PantallaAyudaModulo';

const notaPeriodo = (
  <p>
    En la barra superior elegís la empresa y el período de gestión. Un período cerrado queda en solo lectura:
    se puede consultar, y no se cargan labores, cosechas ni movimientos nuevos de ese período.
  </p>
);

const secciones: SeccionAyuda[] = [
  {
    id: 'general',
    titulo: 'General',
    icono: '🏠',
    contenido: (
      <>
        <h3 className="text-xl font-semibold text-gray-800">Para qué sirve Cultivos</h3>
        <p>
          El módulo ordena campos, lotes y el ciclo del cultivo: qué está sembrado, qué labor se hizo,
          qué insumo se gastó y qué grano quedó en el inventario. El estado del lote no es una lista de
          tareas tachadas. Describe en qué momento del ciclo está el suelo.
        </p>
        {notaPeriodo}
        <h4 className="font-semibold text-gray-800">Puesta en marcha</h4>
        <ol className="list-decimal pl-5 space-y-1">
          <li>Cultivos → Configuración: estados, transiciones y tareas del tipo de cultivo.</li>
          <li>Cultivos → Campos y después Lotes.</li>
          <li>Cultivos → Cultivos: el cultivo con su ciclo en días y el rendimiento esperado.</li>
          <li>Cultivos → Insumos y Maquinaria, para poder costear la labor.</li>
          <li>Cultivos → Labores: la siembra se completa cuando se hizo, no cuando se planifica.</li>
        </ol>
      </>
    ),
  },
  {
    id: 'estados',
    titulo: 'Estados y tareas',
    icono: '🌱',
    contenido: (
      <>
        <h3 className="text-xl font-semibold text-gray-800">Dos cosas distintas</h3>
        <p>
          La labor tiene su propio estado (planificada, en progreso, completada, cancelada, anulada).
          El lote tiene otro (sembrado, crecimiento, floración, cosechado, y los que definas en la
          configuración). Completar una labor no es, por sí solo, pasar el lote de estado. Primero
          cambia la labor. Después, si corresponde, el sistema recalcula el lote.
        </p>
        <p>
          El recálculo corre al completar una labor y una vez por día. No lee las observaciones.
          Escribir «pasar al próximo estado» o «abandono» en un comentario no mueve nada.
        </p>

        <h4 className="font-semibold text-gray-800">En qué orden decide el lote</h4>
        <ol className="list-decimal pl-5 space-y-2">
          <li>
            Si el estado quedó fijado a mano (enfermo, abandono, cosecha anticipada) y no hubo después
            una siembra completada ni una cosecha con fecha posterior a ese día, el lote se queda donde está.
          </li>
          <li>
            Si hay una cosecha vigente de este ciclo (fecha de cosecha igual o posterior a la siembra),
            el lote va al estado de postcosecha del esquema: rebrote, cosechado, levantado o dormancia,
            el que tengas configurado con ese nombre.
          </li>
          <li>
            Si no hay una labor de siembra en estado Completada, el lote vuelve al estado inicial.
            Una siembra planificada o en progreso no cuenta, aunque ya tenga fecha.
          </li>
          <li>
            Si la siembra está completada, el lote entra al estado de sembrado. A partir de ahí mira
            el modo del estado en el que está ahora.
          </li>
        </ol>

        <h4 className="font-semibold text-gray-800">Qué hace cada modo</h4>
        <ul className="list-disc pl-5 space-y-2">
          <li>
            <strong>Tiempo.</strong> Compara los días desde la fecha de siembra con los días mínimos de
            cada estado. Se queda con el de mayor orden cuyos días ya se cumplieron, siempre que no
            retroceda. Un riego, una fertilización o un monitoreo no cambian esa cuenta.
          </li>
          <li>
            <strong>Tareas.</strong> No usa los días. Mira solo las tareas marcadas como hito en el
            estado actual. Si todas tienen una labor Completada de este ciclo, toma la transición de
            salida que avanza (la de menor orden entre las que van hacia adelante). Si el estado no
            tiene ningún hito, no salta: las obligatorias no alcanzan.
          </li>
          <li>
            <strong>Mixto.</strong> Primero aplica los días, como Tiempo. Después, si en el estado al
            que llegó hay hitos y ya están completados en el ciclo, da un paso más por la transición.
          </li>
          <li>
            <strong>Evento.</strong> No usa días ni hitos de labores culturales. Solo reacciona a la
            siembra completada, a la cosecha registrada o a un cambio confirmado a mano.
          </li>
        </ul>
        <p>
          Si el lote todavía no tiene estado de la configuración, el sistema trata el modo como Mixto
          hasta que quede uno guardado.
        </p>

        <h4 className="font-semibold text-gray-800">Qué labor cuenta como hecha</h4>
        <ul className="list-disc pl-5 space-y-2">
          <li>Tiene que estar Completada, no planificada ni en progreso.</li>
          <li>Tiene que tener fecha de realización. Sin esa fecha no cuenta.</li>
          <li>La fecha tiene que ser igual o posterior a la siembra de este ciclo. Una fertilización del año pasado no marca el hito de ahora.</li>
          <li>El tipo de labor tiene que coincidir con el de la tarea (siembra con siembra, cosecha con cosecha).</li>
          <li>Si hay dos hitos, hacen falta las dos labores. Con una sola no abre la transición.</li>
          <li>Obligatoria solo aparece en el panel como pendiente. No abre la transición.</li>
        </ul>

        <h4 className="font-semibold text-gray-800">Ejemplo, día por día</h4>
        <ol className="list-decimal pl-5 space-y-2">
          <li>El lote está en Disponible, modo Mixto. Cargás la siembra para el 1 de noviembre y la dejás planificada. El lote sigue en Disponible.</li>
          <li>El 1 de noviembre la marcás Completada. Recién ahí pasa a Sembrado y esa fecha queda como fecha de siembra.</li>
          <li>El 10 de noviembre completás un riego. El riego no es hito. El lote sigue en Sembrado. Podés cargar otro riego el 20: es otra labor, no la misma fila.</li>
          <li>El estado siguiente dice 25 días y el modo permite el tiempo. El 26 de noviembre, al recalcular, pasa a ese estado aunque no hayas cargado ninguna labor ese día.</li>
          <li>En floración la fertilización está marcada obligatoria y no como hito. Si no la hiciste, el panel avisa. El lote no espera esa fertilización para seguir cuando se cumplan los días.</li>
          <li>Completás la cosecha. El lote pasa al estado de cosecha o de postcosecha del esquema. Planificar la cosecha antes no lo mueve.</li>
          <li>Si en floración confirmás a mano «Enfermo», el lote se queda ahí aunque los días ya den para el estado siguiente. Sale de enfermo cuando confirmás la vuelta, o cuando registrás una siembra o una cosecha con fecha posterior a ese día.</li>
        </ol>
        <p>
          Las tareas que ya estaban cargadas antes de este cambio no son hitos. Hay que marcarlas en
          Configuración si querés que una siembra, una cosecha o un corte abran el estado siguiente.
          En el mismo estado podés tener dos tareas del mismo tipo si el nombre es distinto, por
          ejemplo fertilización de base y fertilización de cobertura.
        </p>
        <p>
          Sin esquema de estados para el tipo de cultivo, el lote usa un calendario de respaldo:
          sembrado al completar la siembra, crecimiento a los 15 días, floración a los 45 y listo
          para cosecha a los 100. Ese respaldo tampoco adelanta por un riego. Los 65 días de
          fructificación y «dos labores de preparación» no se usan.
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
        <h3 className="text-xl font-semibold text-gray-800">Cultivos → Calendario</h3>
        <p>
          Muestra las labores según su fecha de inicio. Una labor planificada con fecha vencida se ve
          atrasada. Completarla no es un tilde aparte: pasa a Completada y, si es un hito, puede
          mover el lote. Reprogramar la fecha solo está permitido mientras sigue planificada.
        </p>
        <p>
          Lo que el sistema calcula solo es el atraso (planificada y fecha anterior a hoy). No hace
          falta marcarlo. No repitas la misma fila para «hacer de nuevo» un riego: creá otra labor.
        </p>
      </>
    ),
  },
  {
    id: 'campos',
    titulo: 'Campos',
    icono: '🌾',
    contenido: (
      <>
        <h3 className="text-xl font-semibold text-gray-800">Cultivos → Campos</h3>
        <p>
          El campo es el predio: nombre, ubicación, superficie y el responsable. Los lotes cuelgan de
          un campo. La ubicación del campo es la que usa el clima cuando el asistente de cultivo arma
          fechas. No cargues un lote suelto sin campo.
        </p>
      </>
    ),
  },
  {
    id: 'lotes',
    titulo: 'Lotes',
    icono: '📍',
    contenido: (
      <>
        <h3 className="text-xl font-semibold text-gray-800">Cultivos → Lotes</h3>
        <p>
          Cada lote tiene superficie, cultivo y un estado. Si el tipo de cultivo tiene esquema, el
          estado sale de esa configuración. No elijas «sembrado» a mano para saltear la siembra: ese
          estado llega cuando la labor de siembra está completada. El panel del lote muestra el camino,
          los hitos pendientes y las tareas obligatorias que todavía no cambian el estado.
        </p>
        <p>
          Un lote, un cultivo del ciclo. Si cambió la campaña, el período de la barra superior tiene
          que ser el vigente antes de cargar la siembra nueva.
        </p>
      </>
    ),
  },
  {
    id: 'cultivos',
    titulo: 'Cultivos',
    icono: '🌿',
    contenido: (
      <>
        <h3 className="text-xl font-semibold text-gray-800">Cultivos → Cultivos</h3>
        <p>
          Acá se registra el cultivo de la empresa: nombre, variedad, ciclo en días y rendimiento
          esperado. El tipo vincula el lote con el esquema de estados. El rendimiento esperado alimenta
          la estimación; el real entra con la cosecha. El sistema no promete ese rinde: lo usa como
          referencia.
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
        <h3 className="text-xl font-semibold text-gray-800">Cultivos → Insumos</h3>
        <p>
          Semilla, fertilizante y fitosanitarios, con unidad, stock y precio. Al completar una labor
          que los usa, el stock baja. Anular una labor ya ejecutada puede devolver el insumo si se
          elige esa opción. No des el alta del mismo producto dos veces con nombres distintos: el
          costo de la labor sale del insumo que elegiste.
        </p>
      </>
    ),
  },
  {
    id: 'maquinaria',
    titulo: 'Maquinaria',
    icono: '🚜',
    contenido: (
      <>
        <h3 className="text-xl font-semibold text-gray-800">Cultivos → Maquinaria</h3>
        <p>
          El parque de máquinas y su costo horario o por hectárea. En la labor se asigna la máquina y
          la mano de obra. El costo de la labor suma insumos, máquina y gente. Si no hay precio, esa
          parte no entra al costo: conviene cargarlo antes de cerrar la labor.
        </p>
      </>
    ),
  },
  {
    id: 'labores',
    titulo: 'Labores',
    icono: '🔧',
    contenido: (
      <>
        <h3 className="text-xl font-semibold text-gray-800">Cultivos → Labores</h3>
        <p>
          Una labor es una ejecución: un riego del 10 de noviembre, no «el riego» en abstracto. La tarea
          de la configuración solo dice si ese tipo está permitido en el estado del lote y si es hito
          u obligatoria. La labor es la fila que cargás, con fecha, insumos y estado propio.
        </p>
        <h4 className="font-semibold text-gray-800">De un estado de la labor al otro</h4>
        <ul className="list-disc pl-5 space-y-2">
          <li><strong>Planificada.</strong> Así nace. Se puede reprogramar la fecha de inicio. Desde acá pasa a En progreso, a Completada o a Cancelada.</li>
          <li><strong>En progreso.</strong> Ya se está haciendo. Desde acá pasa a Completada o a Cancelada. No vuelve a Planificada. La fecha de inicio ya no se reprograma.</li>
          <li><strong>Completada.</strong> Exige fecha de realización. Si no la cargás, queda la de hoy. No puede ser anterior a la fecha de inicio. Esta fila no se vuelve a abrir ni se completa otra vez. Si el trabajo se repite, se crea otra labor.</li>
          <li><strong>Cancelada.</strong> No se va a hacer. Puede volver a Planificada. Al volver, se borra la fecha de realización si hubiera quedado alguna.</li>
          <li><strong>Anulada.</strong> La labor ya se había ejecutado y se deshace con justificación, desde la acción de anular, no eligiendo el estado en la edición. No pasa a ningún otro estado. Si se elige, puede devolver los insumos al stock.</li>
        </ul>
        <p>
          Borrar una labor planificada la deja cancelada y fuera de la lista activa. Una labor en
          progreso o completada no se borra así: hay que anularla.
        </p>
        <h4 className="font-semibold text-gray-800">Qué pasa en el lote al completar</h4>
        <p>
          Al guardar la labor como Completada, el sistema recalcula el lote en el orden de la sección
          Estados y tareas. Si la labor no es un hito del estado actual, el lote no cambia por esa
          labor. Puede cambiar igual ese día si ya se cumplieron los días y el modo es Tiempo o Mixto:
          el recálculo mira el calendario, no solo la labor que acabás de cerrar.
        </p>
        <p>
          Al crear la labor, la lista de tipos sale de las tareas permitidas para el estado actual.
          Ver «riego» en esa lista significa que se puede cargar. No significa que al completarlo el
          lote avance. Una labor de un estado anterior sigue en el historial; no se edita para
          «reusarla» en el estado nuevo.
        </p>
      </>
    ),
  },
  {
    id: 'inventario',
    titulo: 'Inventario de granos',
    icono: '🌽',
    contenido: (
      <>
        <h3 className="text-xl font-semibold text-gray-800">Cultivos → Inventario Granos</h3>
        <p>
          El grano entra con la cosecha registrada. El inventario no se tipea de nuevo si la cosecha ya
          generó el movimiento. Desde ahí se ve qué quedó disponible. Una cosecha de un ciclo anterior
          no debe mezclarse con la siembra nueva: el sistema toma como vigente la cosecha posterior a
          la fecha de siembra del ciclo.
        </p>
      </>
    ),
  },
  {
    id: 'reportes',
    titulo: 'Reportes',
    icono: '📊',
    contenido: (
      <>
        <h3 className="text-xl font-semibold text-gray-800">Cultivos → Reportes</h3>
        <p>
          Resumen de superficie, labores y resultados del período elegido en la barra. Si el período
          está cerrado, el reporte es de consulta. No hace falta exportar y volver a cargar los mismos
          números en Finanzas: el costo sale de las labores y el ingreso de la cosecha.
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
        <h3 className="text-xl font-semibold text-gray-800">Cultivos → Finanzas</h3>
        <p>
          Muestra ingresos y egresos del módulo en el período. El egreso de una labor usa el costo
          calculado con insumos, maquinaria y mano de obra. El ingreso de granos usa la cosecha. Un
          período cerrado no acepta movimientos nuevos. Si falta un precio de insumo, ese costo no
          aparece: se corrige en Insumos, no inventando un número en el reporte.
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
        <h3 className="text-xl font-semibold text-gray-800">Cultivos → Períodos de gestión</h3>
        <p>
          La campaña agrícola agrupa el ciclo de los lotes. Las labores y los costos se imputan al
          período activo de la barra. Cerrar el período evita cargas tarde sobre una campaña ya
          analizada. Abrí el período nuevo antes de la siembra siguiente. Esta pantalla es de
          administración.
        </p>
      </>
    ),
  },
  {
    id: 'configuracion',
    titulo: 'Configuración',
    icono: '⚙️',
    contenido: (
      <>
        <h3 className="text-xl font-semibold text-gray-800">Cultivos → Configuración</h3>
        <p>
          El esquema es por tipo de cultivo. El lote usa el del tipo que tiene asignado.
        </p>
        <ol className="list-decimal pl-5 space-y-2">
          <li>
            <strong>Estados.</strong> Nombre, orden, color, días mínimos y modo. El orden es el camino:
            el recálculo no vuelve a un estado de orden menor. Los días se cuentan desde la fecha de
            siembra, no desde que entraste al estado anterior. El modo dice si ese tramo mira el
            calendario, los hitos, los dos o solo los eventos.
          </li>
          <li>
            <strong>Transiciones.</strong> Unen un estado con el siguiente permitido. Si los hitos
            están completos, se usa la salida que avanza y, si hay más de una, la de menor orden.
            Enfermo o abandono tienen que existir como transición para confirmarlos a mano. El motivo,
            cuando la transición lo pide, se carga en esa confirmación.
          </li>
          <li>
            <strong>Tareas.</strong> Qué labores se pueden cargar en ese estado. Obligatoria avisa en
            el panel. Hito es la única que puede abrir la transición, y solo si el modo es Tareas o
            Mixto. Sin ese tilde, completar la labor no cambia el lote.
          </li>
        </ol>
        <p>
          Se puede copiar una plantilla y después ajustar los días al ciclo del cultivar. Las tareas
          copiadas no vienen como hito: marcá siembra, cosecha o corte después de copiar. Sin esquema,
          el lote usa el calendario de respaldo de 15, 45 y 100 días de la sección Estados y tareas.
        </p>
      </>
    ),
  },
];

const AyudaSistema: React.FC = () => (
  <PantallaAyudaModulo
    titulo="Ayuda de Cultivos"
    bajada="Guía del ciclo del lote, de las labores y del resto de pantallas del módulo."
    secciones={secciones}
  />
);

export default AyudaSistema;
