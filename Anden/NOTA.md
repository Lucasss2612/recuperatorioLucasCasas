# Nota de entrega

**Decisión:** la ficha guardaba una copia del `Robot` (`detail`) y el repositorio guardaba la respuesta de la API sin validarla. Refactoricé para que el ViewModel guarde solo el `selectedId` y derive la ficha y la lista filtrada de la ronda completa, y moví la validación a `RoundValidator`, que corre en el repositorio antes de `replace()`.
**Síntoma:** al pasar de la ronda A a la B, la ficha de G1-02 seguía mostrando Recepción 76 % (copia vieja); y la ronda `invalida` (AMR-03 con 145 %) se guardaba en SQLite sin control.
**Prueba 1:** ronda A, abro G1-02 y activo «Solo batería baja» → lista con GO2-07 (1 de 3) y la ficha de G1-02 sigue abierta; reinicio el servidor con `b` y actualizo → ficha G1-02 · Ascensor · 22 %.
**Prueba 2:** servidor con `invalida`, actualizo → «Ronda rechazada: AMR-03 informa batería 145 %…» y la lista queda igual; cierro la app y la abro sin red → sigue la última ronda válida.
