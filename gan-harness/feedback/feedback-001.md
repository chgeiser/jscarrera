# Evaluación — Iteración 001

## Modo de evaluación

**Alcanzado: `code-only`**, limitado a inspección estática. No hay herramientas de navegador, capturas ni ejecución de comandos disponibles. No se verificaron el servidor, la compilación, las pruebas ni la apariencia real en móvil o escritorio. No se encontraron `spec.md` ni `eval-rubric.md`; los criterios visuales proceden de la petición. Las notas son provisionales y reflejan solo el código inspeccionado.

## Puntuaciones

| Criterio | Nota | Peso del arnés | Ponderado |
|---|---:|---:|---:|
| Design Quality | 5/10 | 0,30 | 1,50 |
| Originality | 4/10 | 0,20 | 0,80 |
| Craft | 4/10 | 0,30 | 1,20 |
| Functionality | 3/10 | 0,20 | 0,60 |
| **Total del arnés** | | | **4,10/10** |

Con los pesos solicitados para esta evaluación (35 %, 30 %, 25 %, 10 %), el total es **4,25/10**. **Veredicto provisional: FAIL**, tanto con umbral 7,0 del arnés como con el solicitado de 7,5. Las notas no constituyen una evaluación visual ni una prueba de funcionamiento.

## Problemas críticos

1. **Evaluación visual y funcional pendiente:** no se dispone de evidencia de renderizado, interacción o ejecución. → Abrir el servidor local y comprobar escritorio, 768 px y 375 px; ejecutar compilación y pruebas antes de considerar el rediseño validado.

## Problemas importantes

1. **Enlaces de gestión sin ruta:** `Sidebar.tsx` ofrece Roles y Configuración, pero `App.tsx` no define `/admin/roles` ni `/admin/settings`; el comodín redirige al inicio. → Implementar esas rutas y sus controles de permisos, o retirar las opciones hasta que existan.
2. **Prueba de QR insuficiente:** `routes.test.tsx` solo comprueba que `App` está definido; no monta la ruta ni comprueba la respuesta. → Añadir pruebas que rendericen `/qr/:publicId` y cubran carga, éxito, 404 y fallo de red.
3. **Foco del menú móvil:** `Sidebar.tsx` oculta el panel mediante transformación, pero sus botones permanecen en el DOM sin `inert` ni control equivalente; tampoco gestiona Escape ni devuelve el foco. → Retirar el panel cerrado del orden de tabulación, controlar Escape y devolver el foco al botón de apertura.
4. **Modal de trabajos sin gestión completa del foco:** `Trabajos.tsx` declara un diálogo modal y maneja Escape, pero no mueve, contiene ni restablece el foco. → Implementar gestión de foco accesible y probar Tab y Shift+Tab.
5. **Actualización automática afirmada sin mecanismo visible:** `QrPortal.tsx` promete actualización automática, pero la consulta se efectúa al montar o cambiar `publicId`. → Implementar actualización periódica o en vivo, con limpieza y manejo de errores, o corregir el texto.

## Problemas menores

1. **Identidad visual poco diferenciada en el código:** el héroe repite el logo y la tipografía usa fuentes del sistema tanto para títulos como para cuerpo. → Explorar composición editorial o fotografía propia y una escala tipográfica distintiva; validar el resultado visualmente.
2. **Duplicación de la acción de agenda:** `Header.tsx` incluye un enlace Agenda y otro Agendar hora con el mismo destino. → Dejar una única acción principal y usar el espacio para navegación diferenciada.

## Cambios desde la iteración anterior

No hay evaluación anterior disponible. El estado del generador declara cambios de paleta, foco y movimiento reducido, pero no se verificó el antes y después.

## Próximos pasos

1. Resolver las rutas inexistentes y añadir pruebas de navegación y del portal QR.
2. Probar teclado y foco en menú y modal; después capturar 375, 768 y 1440 px, incluyendo estados abierto, error y carga.
3. Revisar visualmente contraste, jerarquía, equilibrio de color y personalidad del héroe en las capturas.

## Capturas

Ninguna: no hay herramienta de navegador ni de captura disponible.
