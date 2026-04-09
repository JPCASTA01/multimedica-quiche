# ESTANDAR_VISUAL_MEDIDENT

## Objetivo
Definir el estándar visual oficial de MEDIDENT para unificar módulos, tablas, botones, tarjetas, switches, acciones, tamaños y date pickers.

## Referencias base
- Inventario General
- Listados de Inventario
- Listado de Usuarios
- Formulario de Usuarios
- Calendario modal centrado del Index
- Selectores visuales de módulos como General y Certificaciones

## Regla principal
Todo cambio visual nuevo debe respetar este estándar antes de agregarse al sistema.
Si un módulo antiguo no lo cumple, deberá migrarse progresivamente.

---

## 1. Layout y contenedores
- El ancho máximo de contenido debe trabajar entre 1280px y 1320px.
- El contenedor principal del módulo debe verse limpio, centrado y con aire visual.
- Toda vista debe usar fondo blanco, sombras suaves y bordes redondeados.
- En vistas selectoras de módulos o submódulos, el board principal debe sentirse amplio y premium.

## 2. Colores corporativos
- Azul marino principal: `#0B1F3A`
- Azul acción secundaria: `#1D4ED8`
- Verde oscuro principal: `#214535`
- Verde secundario: `#2F5A43`
- Rojo suave de eliminar: `#FEE2E2`
- Fondo general: `#F4F6F9`

## 3. Tarjetas y accesos
- Padding interno recomendado: 22px
- Border radius: 24px
- Altura mínima sugerida: 138px
- Deben combinar:
    - título fuerte
    - descripción breve
    - botón grande de entrada
- No repetir mini-títulos redundantes dentro de la tarjeta si el encabezado superior ya da contexto suficiente

## 4. Botones
### Regla de color
- Nuevo / Crear / Agregar: verde oscuro
- Editar: azul secundario
- Volver: azul marino
- Eliminar: ícono X circular rojo suave

### Jerarquía visual
- Los botones operativos de tabla deben ser compactos, alineados y consistentes
- Evitar mezclar muchos colores sin regla
- En pantallas tipo selector de módulos, el botón Volver debe verse institucional y discreto en azul marino

## 5. Acciones en listados
### Orden recomendado
1. Editar
2. Acción secundaria si aplica
3. X de eliminar al final

### Regla de eliminación
- Eliminar debe representarse con botón circular rojo suave con X
- No usar botón rectangular “Eliminar” en listados principales salvo dentro de confirmaciones

## 6. Switch oficial
- Preferir switch moderno sobre checkbox tradicional
- Debe ir dentro de una tarjeta pequeña con título y subtítulo
- Estado ON en verde oscuro degradado

## 7. Tablas
### Estructura visual
- Encabezados en mayúscula ligera, gris suave y fondo tenue
- Celdas centradas cuando la data sea numérica, estado o lectura rápida
- Bordes inferiores limpios y espaciado cómodo

### Regla del separador |
- Cuando una celda mezcle varios datos, separarlos visualmente con `|`
- Aplica a detalles compuestos, resúmenes y bloques internos de tablas
- En listados tabulares de módulos, usar columna separadora dedicada con `|` centrado entre cada dato principal
- Implementación estándar recomendada: clase global `col-sep` (ancho fijo, centrado, color suave institucional)

## 8. Formularios
- Altura mínima de inputs: 44px
- Bordes redondeados: 12px
- Focus azul suave con borde limpio
- Formularios en cards blancas con subtítulo explicativo
- Campos agrupados con aire visual
- Estados activos/inactivos con switch, no checkbox plano

## 9. Selector de fecha oficial
### Regla general
- Debe abrirse centrado en pantalla
- Debe usar blur de fondo
- Debe verse como modal limpio
- No debe verse cortado por contenedores, títulos o cards

### Cuándo usarlo
- Filtros importantes
- Dashboards o paneles donde el calendario pueda cortarse
- Módulos donde se quiera una interacción elegante y consistente con el Index

### Reglas visuales
- Backdrop con blur suave oscuro
- Calendario centrado horizontal y verticalmente
- Caja blanca con borde suave, sombra profunda y esquinas redondeadas
- Hover elegante en días
- Día actual con marca verde
- Día seleccionado con degradado azul marino
- Botones inferiores “Hoy” y “Cerrar” consistentes con el sistema

## 10. Regla de estandarización futura
Todo módulo nuevo debe heredar este canon:
- Botón Nuevo = verde oscuro
- Botón Editar = azul secundario
- Botón Volver = azul marino
- Botón Eliminar = X circular roja suave
- Switch moderno = estándar
- Tablas con orden visual y separadores `|`
- Tarjetas y accesos con medidas tipo Inventario General
- Date picker importante = modal centrado con blur

## 11. Prohibiciones
- No usar checkbox simple para activado/desactivado
- No usar botón rectangular “Eliminar” en listas principales
- No mezclar múltiples estilos de botones para la misma acción
- No crear tablas sin respetar alineación y separación visual
- No dejar calendarios cortados debajo de títulos, cards o contenedores
- No repetir subtítulos internos innecesarios dentro de cards grandes de navegación
