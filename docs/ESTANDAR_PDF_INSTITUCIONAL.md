# ESTANDAR_PDF_INSTITUCIONAL

Objetivo: mantener el mismo estilo visual de PDFs de Notas Operatorias/Notas de Evolucion en todo el sistema.

## Fuente oficial de estilo
- Clase base: `src/main/java/com/medident/medident/services/pdf/PdfEstiloInstitucional.java`
- Esta clase concentra:
  - Paleta institucional (`COLOR_BANNER`, `COLOR_HEADER_TABLA`, `COLOR_BORDE_TABLA`).
  - Fuentes base (`titulo`, `subtitulo`, `negrita`, `normal`).
  - Logo oficial (`addLogoSiDisponible`).
  - Celdas estandar (`celdaHeader`, `celdaDato`, `celdaInfoLabel`).

## Reglas obligatorias para nuevos PDFs
1. Usar `PdfEstiloInstitucional.addLogoSiDisponible(...)` en el encabezado.
2. Construir títulos/subtítulos solo con `PdfEstiloInstitucional`.
3. Encabezados de tabla con `celdaHeader`.
4. Celdas de datos con `celdaDato`.
5. Celdas de etiqueta de metadatos con `celdaInfoLabel`.
6. Evitar colores hardcodeados fuera de excepciones justificadas por dominio.

## Reglas de consistencia de contenido
- Título principal centrado.
- Subtítulo con contexto de filtros/fecha de emisión.
- Espaciados compactos y legibles (5f-10f).
- Pie de documento en tono secundario.

## Flujo para migrar un PDF existente
1. Identificar método generador.
2. Reemplazar fuentes y colores por `PdfEstiloInstitucional`.
3. Unificar helpers locales (`addPdfHeader`, `addPdfCell`, etc.).
4. Compilar (`./mvnw.cmd -q -DskipTests compile`).
5. Registrar en bitácora.
