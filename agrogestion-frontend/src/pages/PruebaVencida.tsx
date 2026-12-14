import React from 'react';
import { useNavigate } from 'react-router-dom';
import Button from '../components/ui/Button';
import './Login.css';

const PruebaVencida: React.FC = () => {
  const navigate = useNavigate();

  const salir = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    localStorage.removeItem('empresaActiva');
    localStorage.removeItem('empresaIdValidada');
    localStorage.removeItem('rolUsuario');
    localStorage.removeItem('campanaActiva');
    navigate('/login');
  };

  return (
    <div className="min-h-screen flex items-center justify-center py-12 px-4 login-background">
      <div className="absolute inset-0 login-overlay"></div>
      <div className="relative z-10 max-w-md w-full">
        <div className="login-card p-8 text-center">
          <h2 className="text-2xl font-bold text-gray-800 mb-4">La prueba terminó</h2>
          <p className="text-gray-700 mb-6">
            La prueba gratuita de 4 meses terminó. Tus datos siguen guardados. Escribinos para seguir usando AgroCloud.
          </p>
          <Button variant="primary" size="lg" className="w-full" onClick={salir}>
            Volver al ingreso
          </Button>
        </div>
      </div>
    </div>
  );
};

export default PruebaVencida;
