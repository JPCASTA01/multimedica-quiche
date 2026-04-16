# Safe Change Policy

## Objetivo
Proteger estabilidad de produccion con cambios pequenos, reversibles y verificables.

## Reglas
- No cambiar namespaces internos (`com.medident...`, `medident.*`) en esta etapa.
- No introducir cambios disruptivos de autenticacion/rutas sin pruebas funcionales.
- Preferir diffs minimos con alcance acotado.
- Todo cambio relevante debe poder revertirse rapido.

## Validacion minima
1. Compila: `./mvnw.cmd -q -DskipTests compile`
2. Revisar que no se alteren rutas criticas accidentalmente.
3. Registrar decision en bitacora cuando el cambio sea importante.
