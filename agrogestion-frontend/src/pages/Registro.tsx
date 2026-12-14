import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import Button from '../components/ui/Button';
import Input from '../components/ui/Input';
import { authService } from '../services/apiServices';
import './Login.css';

const MODULOS_ALTA = [
  { codigo: 'CULTIVOS', nombre: 'Cultivos' },
  { codigo: 'PORCINOS', nombre: 'Porcinos' },
  { codigo: 'AVICOLA_CRIANZA', nombre: 'Avícola crianza' },
  { codigo: 'AVICOLA_HUEVOS', nombre: 'Avícola postura' },
  { codigo: 'FEEDLOT', nombre: 'Engorde a corral' },
  { codigo: 'LECHERIA', nombre: 'Lechería' },
];

const Registro: React.FC = () => {
  const [nombre, setNombre] = useState('');
  const [email, setEmail] = useState('');
  const [clave, setClave] = useState('');
  const [confirmacion, setConfirmacion] = useState('');
  const [establecimiento, setEstablecimiento] = useState('');
  const [modulos, setModulos] = useState<string[]>([]);
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState('');
  const [listo, setListo] = useState(false);

  const handleSubmit = async (evento: React.FormEvent) => {
    evento.preventDefault();
    setError('');

    if (!nombre.trim() || !email.trim() || !clave || !confirmacion) {
      setError('Completá nombre, correo y contraseña.');
      return;
    }
    if (clave !== confirmacion) {
      setError('Las contraseñas no coinciden.');
      return;
    }
    if (!/^(?=.*[A-Za-zÁÉÍÓÚÜáéíóúüÑñ])(?=.*\d).{8,72}$/.test(clave)) {
      setError('La contraseña debe tener entre 8 y 72 caracteres, una letra y un número.');
      return;
    }
    if (modulos.length < 1 || modulos.length > 2) {
      setError('Elegí uno o dos módulos. El acceso gratuito no incluye más.');
      return;
    }

    setCargando(true);
    try {
      await authService.register({
        name: nombre.trim(),
        email: email.trim(),
        password: clave,
        nombreEstablecimiento: establecimiento.trim() || undefined,
        modulos,
      });
      setListo(true);
    } catch (err: unknown) {
      const datos = (err as { response?: { data?: string | { errors?: Record<string, string> } } }).response?.data;
      if (typeof datos === 'string' && datos.trim()) {
        setError(datos);
        return;
      }
      const errores = typeof datos === 'object' && datos ? datos.errors : undefined;
      const detalle = errores
        ? Object.values(errores).find((mensaje) => typeof mensaje === 'string')
        : undefined;
      setError(detalle || 'No se pudo completar el registro. Revisá los datos e intentá de nuevo.');
    } finally {
      setCargando(false);
    }
  };

  return (
    <div className="registro-pagina min-h-screen flex justify-center py-8 px-4 sm:px-6 lg:px-8 login-background">
      <div className="absolute inset-0 login-overlay"></div>
      <div className="relative z-10 w-full max-w-4xl space-y-6">
        <div>
          <h2 className="mt-6 text-center text-4xl font-extrabold text-white login-title">AgroCloud</h2>
          <p className="mt-2 text-center text-lg text-white login-subtitle">Crear cuenta</p>
          <p className="mt-1 text-center text-sm text-gray-200 login-subtitle">El acceso es gratuito</p>
        </div>

        <div className="login-card rounded-xl p-8">
          {listo ? (
            <div className="text-center">
              <p className="text-gray-700 mb-4">
                Si los datos son válidos, enviamos un correo para confirmar la cuenta. Abrí ese enlace antes de ingresar.
              </p>
              <p className="text-sm text-gray-600 mb-6">
                Si ya te habías registrado y no te llegó, volvé al ingreso e intentá entrar: desde ahí podés reenviar la confirmación.
              </p>
              <Link to="/login">
                <Button variant="primary" size="lg" className="w-full">Ir al ingreso</Button>
              </Link>
            </div>
          ) : (
            <form className="space-y-2" onSubmit={handleSubmit}>
              {error && (
                <div className="mb-4 p-3 bg-red-50 border border-red-200 rounded-lg">
                  <p className="text-sm text-red-700 font-medium">{error}</p>
                </div>
              )}
              <div className="grid grid-cols-1 md:grid-cols-2 md:gap-x-6">
                <Input label="Nombre" placeholder="Tu nombre" value={nombre} onChange={setNombre} required data-testid="registro-nombre" />
                <Input label="Email" type="email" placeholder="tu@correo.com" value={email} onChange={setEmail} required data-testid="registro-email" />
                <Input
                  label="Establecimiento"
                  placeholder="Si lo dejás vacío, usamos tu nombre"
                  value={establecimiento}
                  onChange={setEstablecimiento}
                  className="md:col-span-2"
                  data-testid="registro-establecimiento"
                />
                <Input label="Contraseña" type="password" placeholder="Mínimo 8 caracteres" value={clave} onChange={setClave} required data-testid="registro-clave" />
                <Input label="Confirmar contraseña" type="password" placeholder="Repetí la contraseña" value={confirmacion} onChange={setConfirmacion} required data-testid="registro-confirmacion" />
              </div>
              <fieldset className="mt-2">
                <legend className="block text-sm font-medium text-gray-700 mb-2">Módulos (hasta 2)</legend>
                <div className="grid grid-cols-2 sm:grid-cols-3 gap-2">
                  {MODULOS_ALTA.map((modulo) => {
                    const elegido = modulos.includes(modulo.codigo);
                    const bloqueado = !elegido && modulos.length >= 2;
                    return (
                      <label key={modulo.codigo} className={`flex items-center gap-2 text-sm text-gray-700 ${bloqueado ? 'opacity-50' : ''}`}>
                        <input
                          type="checkbox"
                          checked={elegido}
                          disabled={bloqueado}
                          data-testid={`registro-modulo-${modulo.codigo}`}
                          onChange={() => {
                            setError('');
                            setModulos((actuales) => {
                              if (actuales.includes(modulo.codigo)) {
                                return actuales.filter((codigo) => codigo !== modulo.codigo);
                              }
                              if (actuales.length >= 2) {
                                return actuales;
                              }
                              return [...actuales, modulo.codigo];
                            });
                          }}
                        />
                        {modulo.nombre}
                      </label>
                    );
                  })}
                </div>
              </fieldset>
              <p className="text-xs text-gray-500">El acceso gratuito incluye hasta dos módulos. Al ingresar por primera vez vas a aceptar las condiciones de uso.</p>
              <Button type="submit" variant="primary" size="lg" disabled={cargando} className="w-full mt-4" data-testid="registro-enviar">
                {cargando ? 'Creando cuenta...' : 'Crear cuenta'}
              </Button>
              <div className="text-center mt-4">
                <Link to="/login" className="text-sm text-blue-600 hover:text-blue-500">Ya tengo cuenta</Link>
              </div>
            </form>
          )}
        </div>
      </div>
    </div>
  );
};

export default Registro;
