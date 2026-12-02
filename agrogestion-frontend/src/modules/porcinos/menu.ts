import { MenuItem } from '../../core/types/module.types';

export const porcinosMenu: MenuItem[] = [
  {
    id: 'panel',
    nombre: 'Panel',
    icono: 'BarChart',
    ruta: '/porcinos/panel',
  },
  {
    id: 'calendario',
    nombre: 'Calendario',
    icono: 'CalendarDays',
    ruta: '/porcinos/calendario',
  },
  {
    id: 'reproduccion',
    nombre: 'Reproducción',
    icono: 'Heart',
    ruta: '/porcinos/reproduccion',
  },
  {
    id: 'lotes',
    nombre: 'Lotes de engorde',
    icono: 'List',
    ruta: '/porcinos/lotes',
  },
  {
    id: 'dietas',
    nombre: 'Dietas',
    icono: 'Utensils',
    ruta: '/porcinos/dietas',
  },
  {
    id: 'insumos',
    nombre: 'Insumos',
    icono: 'Package',
    ruta: '/porcinos/insumos',
  },
  {
    id: 'finanzas',
    nombre: 'Finanzas',
    icono: 'DollarSign',
    ruta: '/porcinos/finanzas',
    permisos: ['canViewFinances'],
  },
  {
    id: 'ventas',
    nombre: 'Ventas',
    icono: 'DollarSign',
    ruta: '/porcinos/ventas',
  },
  {
    id: 'sanidad',
    nombre: 'Sanidad',
    icono: 'Syringe',
    ruta: '/porcinos/sanidad',
  },
  {
    id: 'establecimientos',
    nombre: 'Establecimientos',
    icono: 'Warehouse',
    ruta: '/porcinos/establecimientos',
  },
  {
    id: 'catalogos',
    nombre: 'Catálogos',
    icono: 'BookOpen',
    ruta: '/porcinos/catalogos',
  },
  {
    id: 'reportes',
    nombre: 'Reportes',
    icono: 'BarChart',
    ruta: '/porcinos/reportes',
  },
  {
    id: 'periodos-gestion',
    nombre: 'Períodos de gestión',
    icono: 'CalendarDays',
    ruta: '/porcinos/configuracion/periodos',
  },
  {
    id: 'ayuda',
    nombre: 'Ayuda',
    icono: 'Book',
    ruta: '/porcinos/ayuda',
  },
];
