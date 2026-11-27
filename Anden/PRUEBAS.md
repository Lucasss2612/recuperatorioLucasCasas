# Qué probar y qué capturar

Antes de empezar: `python simulador.py a`, `adb reverse tcp:8765 tcp:8765`, Actualizar flota.

| # | Pedido | Pasos | Resultado esperado | Captura |
|---|---|---|---|---|
| 1 | Filtro | Activar «Solo batería baja» | Solo GO2-07 (29 %), «Unidades (1 de 3)». AMR-03 (30 %) no aparece | cap1-filtro |
| 2 | Filtro + rotación | Con el filtro activo, rotar el emulador | El switch sigue activo y la lista filtrada | cap2-rotacion |
| 3 | Filtro sin red | Detener el servidor, desactivar el filtro | Vuelven las 3 unidades | cap3-filtro-sin-red |
| 4 | Seguir unidad | Abrir G1-02 en A; reiniciar con `b`; Actualizar | Ficha G1-02 · Ascensor · 22 % | cap4-ronda-b |
| 5 | Filtro no toca la ficha | Con la ficha de G1-02 (76 %) abierta, activar el filtro | La ficha sigue abierta aunque G1-02 no esté en la lista | cap5-ficha-con-filtro |
| 6 | Unidad que desaparece | Abrir GO2-07 en A; reiniciar con `b`; Actualizar | La ficha se cierra y el estado lo informa | cap6-ficha-cerrada |
| 7 | Revisada | Abrir G1-02 → Marcar como revisada (2 veces) | «✓ Revisada», un solo ✓ en la lista | cap7-revisada |
| 8 | Revisada persiste | Actualizar; cerrar la app (deslizar en recientes) y abrir sin servidor; abrir G1-02 | Sigue «✓ Revisada» | cap8-revisada-reinicio |
| 9 | Ronda inválida | Reiniciar con `invalida`; Actualizar | «Ronda rechazada: AMR-03 informa batería 145 %…», la lista no cambia | cap9-rechazo |
| 10 | Inválida + reinicio | Cerrar y abrir la app | Sigue la última ronda válida | cap10-rechazo-reinicio |
| 11 | Ronda vacía | Reiniciar con `vacia`; Actualizar | «Unidades (0)» aceptado, sin error | cap11-vacia |

Al final dejar el servidor en `a`.
