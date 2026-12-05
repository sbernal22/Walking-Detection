# Progreso

## Cambio de criterio de movimiento

La prueba en el dispositivo (HONOR RKY-LX3, Android 14) mostró que `sustained` no llegó a `SÍ` ni caminando rápido: el filtro exigía 12 pasos, cadencia mínima de 0.8 pasos/s y ausencia de huecos mayores a 2 s. Se descarta seguir ajustando ese criterio por ahora.

La cascada usa un criterio simplificado de **movimiento reciente**: al menos `recentMovementMinSteps` (6) pasos en los últimos `stepWindowMs` (15 s) y que el último paso haya ocurrido hace `recentMovementMaxAgeMs` (3 s) o menos. Ambos valores están en `DetectionConfig`.

Este criterio puede dar **más falsos positivos**: sacudir el teléfono o movimientos breves pero repetidos pueden cumplirlo. Se acepta temporalmente para completar el flujo mínimo; las métricas y el CSV de evaluación quedan para el final.

## Cascada implementada

Orden: pantalla encendida → movimiento reciente → orientación → rostro con ML Kit → notificación. Tras cada uso de la cámara se respeta `postCameraWaitMs` y entre avisos `alertCooldownMs`.

El HONOR de prueba no expone giroscopio, sensor de gravedad ni `TYPE_STEP_DETECTOR`. No se implementó la opción de giroscopio ni de sensor de gravedad: la orientación estima la gravedad con un filtro pasa-bajos sobre el acelerómetro y calcula `acos(gz/|g|)`, aceptando 20–60° desde la horizontal. La estabilidad mide la variación de esa inclinación en ~1 s, con umbral configurable y tolerante a la caminata.

Pasos y orientación comparten **un solo registro del acelerómetro** (`StepSensorMonitor`). Si en otro dispositivo existiera `TYPE_STEP_DETECTOR`, se usaría para pasos y el acelerómetro seguiría alimentando solo la orientación.

El diagnóstico de `sustained` (motivos, candidatos rechazados, etc.) permanece solo como observación; ya no gobierna la cascada.
