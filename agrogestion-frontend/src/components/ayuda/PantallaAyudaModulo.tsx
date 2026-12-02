import React, { useState } from 'react';

export interface SeccionAyuda {
  id: string;
  titulo: string;
  icono: string;
  contenido: React.ReactNode;
}

interface PantallaAyudaModuloProps {
  titulo: string;
  bajada: string;
  secciones: SeccionAyuda[];
}

/**
 * Guía de un módulo: una sección por pantalla del menú, con el período de la barra superior.
 */
const PantallaAyudaModulo: React.FC<PantallaAyudaModuloProps> = ({ titulo, bajada, secciones }) => {
  const [seccionActiva, setSeccionActiva] = useState(secciones[0]?.id ?? 'general');
  const activa = secciones.find((seccion) => seccion.id === seccionActiva) ?? secciones[0];

  return (
    <div className="p-4 md:p-6 max-w-6xl mx-auto">
      <h2 className="text-2xl font-bold text-gray-800 mb-2">{titulo}</h2>
      <p className="text-gray-600 mb-6">{bajada}</p>
      <div className="flex flex-col md:flex-row gap-4">
        <nav className="md:w-64 flex md:flex-col gap-2 overflow-x-auto">
          {secciones.map((seccion) => (
            <button
              key={seccion.id}
              type="button"
              onClick={() => setSeccionActiva(seccion.id)}
              className={`text-left px-3 py-2 rounded-lg border whitespace-nowrap ${
                seccion.id === activa?.id
                  ? 'bg-emerald-600 text-white border-emerald-600'
                  : 'bg-white text-gray-700 border-gray-200'
              }`}
            >
              {seccion.icono} {seccion.titulo}
            </button>
          ))}
        </nav>
        <article className="flex-1 bg-white border border-gray-200 rounded-xl p-5 space-y-4 text-gray-700 leading-relaxed">
          {activa?.contenido}
        </article>
      </div>
    </div>
  );
};

export default PantallaAyudaModulo;
