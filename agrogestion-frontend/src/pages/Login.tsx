import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import { useEmpresa } from '../contexts/EmpresaContext';
import { authService } from '../services/apiServices';
import Button from '../components/ui/Button';
import Input from '../components/ui/Input';
import EmpresaSelector from '../components/EmpresaSelector';
import EulaModal from '../components/EulaModal';
import './Login.css';

const Login: React.FC = () => {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [mostrarSelectorEmpresa, setMostrarSelectorEmpresa] = useState(false);
  const [mostrarEulaModal, setMostrarEulaModal] = useState(false);
  const [ticketEula, setTicketEula] = useState('');
  const [correoPendiente, setCorreoPendiente] = useState(false);
  const [rememberMe, setRememberMe] = useState(true); // Por defecto activado
  const { login } = useAuth();
  const { empresasUsuario, cargarEmpresasUsuario, cambiarEmpresa } = useEmpresa();
  const navigate = useNavigate();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(''); // Limpiar errores previos
    
    if (!username || !password) {
      setError('Por favor completa todos los campos');
      return;
    }

    setLoading(true);
    
    try {
      const success = await login(username, password, rememberMe);
      
      if (success) {
        // Cargar empresas del usuario
        const empresasCargadas = await cargarEmpresasUsuario();
        
        // Usar las empresas cargadas directamente
        irDespuesDelIngreso(empresasCargadas.length);
      } else {
        setError('❌ Email o contraseña incorrectos. Por favor, verifica tus credenciales.');
      }
    } catch (err: any) {
      // Verificar si es un error de EULA no aceptado (flujo esperado)
      const isEulaError = 
        (err as any).isEulaError ||
        (err.response?.status === 403 && err.response?.data?.error === 'EULA_NO_ACEPTADO');
      
      if (isEulaError) {
        setTicketEula(err.response?.data?.ticket || err.eulaError?.ticket || '');
        setMostrarEulaModal(true);
        setLoading(false);
        setError('');
        return;
      }

      if (err.response?.status === 403 && err.response?.data?.error === 'CORREO_NO_VERIFICADO') {
        setCorreoPendiente(true);
        setError(err.response.data.message || 'Confirmá tu correo antes de ingresar.');
        setLoading(false);
        return;
      }
      
      // Log completo para otros errores reales
      console.error('❌ [Login] Error en handleSubmit:', err);
      
      if (err?.code === 'ECONNABORTED') {
        setError('⏱️ El servidor tardó demasiado en responder. Verificá que el backend esté corriendo en el puerto 8080 y que haya terminado de iniciar.');
      } else {
        setError('❌ Error al conectar con el servidor. Por favor, intenta nuevamente.');
      }
    } finally {
      setLoading(false);
    }
  };
  
  const handleEulaAceptado = async () => {
    console.log('📄 [Login] EULA aceptado, cerrando modal y reintentando login');
    setMostrarEulaModal(false);
    // Intentar login nuevamente después de aceptar EULA
    try {
      setLoading(true);
      console.log('📄 [Login] Intentando login después de aceptar EULA...');
      const success = await login(username, password, rememberMe);
      console.log('📄 [Login] Resultado del login después de EULA:', success);
      
      if (success) {
        console.log('✅ [Login] Login exitoso después de EULA, cargando empresas...');
        const empresasCargadas = await cargarEmpresasUsuario();
        console.log('📄 [Login] Empresas cargadas:', empresasCargadas.length);
        irDespuesDelIngreso(empresasCargadas.length);
      } else {
        console.warn('⚠️ [Login] Login falló después de aceptar EULA');
        setError('Error al iniciar sesión después de aceptar el EULA. Por favor, intente nuevamente.');
      }
    } catch (err: any) {
      console.error('❌ [Login] Error en handleEulaAceptado:', err);
      console.error('❌ [Login] Error response:', err.response);
      console.error('❌ [Login] Error data:', err.response?.data);
      setError(err.response?.data?.message || 'Error al iniciar sesión después de aceptar el EULA. Por favor, intente nuevamente.');
    } finally {
      setLoading(false);
    }
  };

  const esSuperAdministrador = () => {
    try {
      const guardado = localStorage.getItem('user');
      if (!guardado) {
        return false;
      }
      return JSON.parse(guardado).roleName === 'SUPERADMIN';
    } catch {
      return false;
    }
  };

  const irDespuesDelIngreso = (cantidadEmpresas: number) => {
    if (esSuperAdministrador()) {
      if (cantidadEmpresas > 1) {
        setMostrarSelectorEmpresa(true);
        return;
      }
      navigate('/dashboard-legacy');
      return;
    }

    if (cantidadEmpresas > 1) {
      setMostrarSelectorEmpresa(true);
    } else if (cantidadEmpresas === 1) {
      navigate('/dashboard');
    } else {
      setError('No tienes acceso a ninguna empresa. Contacta al administrador.');
    }
  };

  const handleEmpresaSeleccionada = async (empresaIdDestino: number) => {
    try {
      await cambiarEmpresa(empresaIdDestino);
      setMostrarSelectorEmpresa(false);
      navigate(esSuperAdministrador() ? '/dashboard-legacy' : '/select-module');
    } catch {
      setError('No se pudo seleccionar la empresa. Intentá de nuevo.');
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center py-12 px-4 sm:px-6 lg:px-8 login-background">
      {/* Overlay oscuro para mejorar legibilidad */}
      <div className="absolute inset-0 login-overlay"></div>
      
      {/* Contenido del login */}
      <div className="relative z-10 max-w-md w-full space-y-8">
        <div>
          <h2 className="mt-6 text-center text-4xl font-extrabold text-white login-title">
            AgroCloud
          </h2>
          <p className="mt-2 text-center text-lg text-white login-subtitle">
            Sistema de Gestión Agropecuaria
          </p>
          <p className="mt-1 text-center text-sm text-gray-200 login-subtitle">
            Tecnología moderna para el campo argentino
          </p>
        </div>
        
        <form className="mt-8 space-y-6" onSubmit={handleSubmit}>
          <div className="login-card rounded-xl p-8">
            {/* Mensaje de error visible */}
            {error && (
              <div className="mb-4 p-3 bg-red-50 border border-red-200 rounded-lg">
                <p className="text-sm text-red-700 font-medium">{error}</p>
                {correoPendiente && (
                  <button
                    type="button"
                    className="mt-2 text-sm text-red-800 underline"
                    onClick={async () => {
                      try {
                        await authService.reenviarVerificacion(username);
                        setError('Si el correo está pendiente, enviamos un nuevo enlace.');
                      } catch {
                        setError('No se pudo reenviar el correo. Intentá más tarde.');
                      }
                    }}
                  >
                    Reenviar correo de confirmación
                  </button>
                )}
              </div>
            )}
            
            <Input
              label="Email"
              type="email"
              placeholder="Ingrese su email"
              value={username}
              onChange={(value) => {
                setUsername(value);
                setError('');
                setCorreoPendiente(false);
              }}
              data-testid="email-input"
              required
            />
            
            <Input
              label="Contraseña"
              type="password"
              placeholder="Ingrese su contraseña"
              value={password}
              onChange={(value) => {
                setPassword(value);
                setError(''); // Limpiar error al escribir
              }}
              data-testid="password-input"
              required
            />
            
            {/* Checkbox para mantener sesión iniciada */}
            <div className="flex items-center space-x-2 mb-4">
              <input
                type="checkbox"
                id="rememberMe"
                checked={rememberMe}
                onChange={(e) => setRememberMe(e.target.checked)}
                className="w-4 h-4 text-blue-600 bg-gray-100 border-gray-300 rounded focus:ring-blue-500 focus:ring-2"
              />
              <label htmlFor="rememberMe" className="text-sm text-gray-700 cursor-pointer">
                Mantener sesión iniciada
              </label>
            </div>
            
            <div className="text-right">
              <Link to="/forgot-password" className="text-sm text-blue-600 hover:text-blue-500 transition-colors login-link">
                ¿Olvidaste tu contraseña?
              </Link>
            </div>
            
            <Button
              type="submit"
              variant="primary"
              size="lg"
              disabled={loading}
              className="w-full mt-6"
              data-testid="login-button"
            >
              {loading ? 'Iniciando sesión...' : 'Iniciar Sesión'}
            </Button>

            <p className="mt-4 text-center text-sm text-gray-600">
              ¿No tenés cuenta?{' '}
              <Link to="/registro" className="text-blue-600 hover:text-blue-500 login-link">
                Crear cuenta
              </Link>
            </p>
            
          </div>
        </form>
      </div>

      {/* Modal de Selección de Empresa */}
      {mostrarSelectorEmpresa && (
        <div className="fixed inset-0 bg-gray-600 bg-opacity-50 overflow-y-auto h-full w-full z-50">
          <div className="relative top-20 mx-auto p-5 border w-96 shadow-lg rounded-md bg-white">
            <div className="mt-3">
              <h3 className="text-lg font-medium text-gray-900 mb-4">
                🏢 Seleccionar Empresa
              </h3>
              <p className="text-sm text-gray-600 mb-4">
                Tienes acceso a múltiples empresas. Selecciona con cuál deseas trabajar:
              </p>
              
              <div className="space-y-3">
                {empresasUsuario.map((usuarioEmpresa) => (
                  <button
                    key={usuarioEmpresa.id}
                    onClick={() => handleEmpresaSeleccionada(usuarioEmpresa.empresaId)}
                    className="w-full p-4 text-left border border-gray-200 rounded-lg hover:bg-gray-50 focus:outline-none focus:ring-2 focus:ring-blue-500"
                  >
                    <div className="flex items-center space-x-3">
                      <div className="w-10 h-10 bg-blue-100 rounded-full flex items-center justify-center">
                        <span className="text-blue-600 text-sm font-medium">
                          {usuarioEmpresa.empresaNombre?.charAt(0)?.toUpperCase() || 'E'}
                        </span>
                      </div>
                      <div className="flex-1">
                        <h4 className="text-sm font-medium text-gray-900">
                          {usuarioEmpresa.empresaNombre || 'Empresa'}
                        </h4>
                        <p className="text-xs text-gray-500">
                          Rol: {usuarioEmpresa.rol} • Estado: {usuarioEmpresa.estado}
                        </p>
                      </div>
                    </div>
                  </button>
                ))}
              </div>
              
              <div className="mt-4 pt-4 border-t border-gray-200">
                <button
                  onClick={() => {
                    setMostrarSelectorEmpresa(false);
                    // Logout si cancela
                    localStorage.removeItem('token');
                    localStorage.removeItem('user');
                    window.location.reload();
                  }}
                  className="w-full bg-gray-300 text-gray-700 px-4 py-2 rounded-md hover:bg-gray-400"
                >
                  Cancelar
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Modal de EULA */}
      {mostrarEulaModal && (
        <EulaModal
          ticket={ticketEula}
          onAceptar={handleEulaAceptado}
          onCancelar={() => {
            setMostrarEulaModal(false);
            setError('Debe aceptar el EULA para acceder al sistema.');
          }}
        />
      )}
    </div>
  );
};

export default Login;
