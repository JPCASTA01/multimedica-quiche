
        function recalcularPrecio() {
            const costo = parseFloat(document.getElementById('costo').value);
            const porc  = parseFloat(document.getElementById('porcentajeGanancia').value);
            if (!isNaN(costo) && !isNaN(porc)) {
                const precio = costo * (1 + (porc / 100));
                document.getElementById('precioVenta').value = precio.toFixed(2);
            }
        }
        document.getElementById('costo').addEventListener('input', recalcularPrecio);
        document.getElementById('porcentajeGanancia').addEventListener('input', recalcularPrecio);
    