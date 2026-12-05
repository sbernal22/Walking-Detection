## Detector de uso del celular al caminar - Informe de propuesta

## Objetivo y alcance

La app avisa con una notificación cuando el usuario camina mirando la pantalla del celular. Combina sensores de movimiento, el estado de la pantalla y una verificación final con la cámara frontal mediante procesamiento de imágenes.

- Detecta: caminata sostenida (no unos pocos centímetros de movimiento) con el celular en mano y el rostro mirando la pantalla.

- Descarta: celular en bolsillo o mochila, y usuario quieto.

- Plataforma: Android. iOS queda fuera por las restricciones de cámara en segundo plano (ver sección 4).

## Arquitectura por etapas

El sistema es un filtro en cascada: cada etapa descarta casos y solo si todas dan positivo se activa la cámara. Las etapas baratas van primero, así la cámara se usa pocas veces.

- 1. Caminata: el acelerómetro detecta pasos sostenidos (detector de pasos de Android o picos de aceleración en ~1.5-2.5 Hz).

- 2. Pantalla encendida: se verifica que la pantalla esté activa. Si está apagada, el usuario no la está mirando y el proceso termina aquí, sin costo de batería.

- 3. Orientación del celular: giroscopio y gravedad indican si está inclinado ~20-60° y estable, como al leer la pantalla. En bolsillo o mochila la orientación y la vibración son distintas.

- 4. Confirmación con cámara: se captura un frame de la cámara frontal y se detecta si hay un rostro mirando la pantalla (ML Kit Face Detection o MediaPipe: ángulo de cabeza y ojos abiertos).

- 5. Notificación: si las cuatro etapas dan positivo, se avisa al usuario.

## Uso de sensores

Tres fuentes baratas filtran la mayoría de los casos antes de tocar la cámara.

| Señal | Fuente (Android) | Qué indica |
| --- | --- | --- |
| Pasos / caminata | Acelerómetro, TYPE_STEP_DETECTOR, | El usuario avanza de forma |
|   | permiso ACTIVITY_RECOGNITION | sostenida |
| Orientación | Giroscopio + gravedad | Celular inclinado y estable, como al |
|   |   | leer |
| Pantalla encendida | ACTION_SCREEN_ON, | La pantalla está activa; si no, nadie |
|   | isInteractive() | la mira |

Para cuidar la batería se usa muestreo moderado y agrupación de lecturas (batching), y la cámara solo se activa cuando las tres señales coinciden.


## Cámara en segundo plano

El sistema operativo restringe el uso de la cámara cuando la app no está en pantalla, y esto condiciona el diseño.

- Android 9+: bloquea el acceso a la cámara para apps en segundo plano. La solución es un foreground service con notificación persistente visible.

- Android 11+: el servicio debe declarar su tipo (camera) en el manifiesto.

- iOS: no permite usar la cámara en segundo plano, por eso el proyecto se limita a Android.

La solución adoptada es un foreground service que mantiene activa la lectura de sensores y solicita la cámara únicamente para capturar un frame cuando las etapas previas dan positivo. Así la cámara se usa de forma breve y puntual, no de forma continua.

## Privacidad y consentimiento

Activar la cámara de forma oculta es sensible, así que el diseño es transparente:

- Consentimiento explícito del usuario al instalar y al otorgar los permisos de cámara y reconocimiento de actividad.

- Notificación persistente que indica que la app está activa.

- El frame se procesa en el dispositivo y se descarta de inmediato, sin guardarlo ni enviarlo.

## Evaluación y stack tecnológico

Evaluación. Se grabarán datos etiquetados caminando con el celular en mano, en el bolsillo y en la mochila, y se medirá precisión y recall del clasificador. Casos difíciles a analizar: ir de pasajero en un bus y mirar el celular caminando muy lento.

Stack. Kotlin y Android Studio para acceso directo a sensores y servicios en segundo plano; ML Kit Face Detection (o MediaPipe) para la verificación de rostro, sin entrenar modelos propios.
