# Diagrama de Gantt — Yalliq

Fechas tomadas del tablero del equipo. Cada sprint dura 10 días hábiles.
Las fechas del Sprint 1 son aproximadas (el tablero no las registra).

## Resumen por sprint

```mermaid
gantt
    title Yalliq · Cronograma del proyecto
    dateFormat YYYY-MM-DD
    axisFormat %d/%m

    section Sprints
    Sprint 1 · Base (aulas, cuentas, perfiles)        :s1, 2026-10-05, 2026-10-17
    Sprint 2 · Acceso, alumnos, catálogo y mapa       :s2, 2026-10-19, 2026-10-31
    Sprint 3 · Configuración, dashboard, lectura      :s3, 2026-10-30, 2026-11-13
    Sprint 4 · IA de voz, evaluación y reportes       :s4, 2026-11-13, 2026-11-27
    Cierre · Integración, documentación y sustentación :s5, 2026-11-27, 2026-12-04
```

## Detalle por módulo e historia de usuario

```mermaid
gantt
    title Yalliq · Historias de usuario por integrante
    dateFormat YYYY-MM-DD
    axisFormat %d/%m

    section Sprint 1
    US-43 Crear cuentas de docentes (Daniela)          :2026-10-05, 2026-10-17
    US-23 Registrar aula multigrado (Noemí)            :2026-10-05, 2026-10-17
    US-01 Perfiles con avatar del aula (Karla)         :2026-10-05, 2026-10-17

    section Admin · Daniela
    US-44 Colegios y asignación de docentes            :2026-10-20, 2026-10-22
    US-45 Roles y permisos                             :2026-10-21, 2026-10-30
    US-39 Registrar lecturas en el catálogo            :2026-10-26, 2026-10-28
    US-40 Clasificar lecturas por grado y dificultad   :2026-10-26, 2026-10-29
    US-46 Activar y desactivar cuentas                 :2026-10-29, 2026-10-31
    US-41 Editar y desactivar lecturas                 :2026-10-30, 2026-11-03
    US-51 Configurar la evaluación de voz              :2026-11-02, 2026-11-05
    US-52 Configurar la validación ortográfica         :2026-11-04, 2026-11-06
    US-53 Reglas de puntos y estrellas                 :2026-11-06, 2026-11-10
    US-47 Reportes por colegio y aula                  :2026-11-09, 2026-11-13
    US-54 Reglas de desbloqueo de niveles              :2026-11-13, 2026-11-17
    US-42 Recursos (imágenes y audios) por lectura     :2026-11-16, 2026-11-20
    US-48 Mapa de calor por zona y competencia         :2026-11-19, 2026-11-21
    US-49 Filtros de reportes                          :2026-11-20, 2026-11-23
    US-50 Exportar reportes a PDF y Excel              :2026-11-23, 2026-11-25
    US-20 Sugerencias de corrección                    :2026-11-26, 2026-11-27

    section Docente · Noemí
    US-24 Registrar alumnos                            :2026-10-20, 2026-10-28
    US-26 Editar y desactivar alumnos                  :2026-10-21, 2026-10-28
    US-25 Avatar y PIN de cada alumno                  :2026-10-22, 2026-10-24
    US-35 Elegir lectura del catálogo                  :2026-10-24, 2026-10-29
    US-36 Asignar tarea a un alumno                    :2026-10-24, 2026-10-29
    US-37 Asignar tarea a un grupo                     :2026-10-27, 2026-10-31
    US-27 Dashboard con semáforo                       :2026-10-30, 2026-11-04
    US-30 Alumnos que necesitan refuerzo               :2026-11-04, 2026-11-05
    US-28 Filtros del dashboard                        :2026-11-05, 2026-11-06
    US-29 Detalle del progreso del alumno              :2026-11-06, 2026-11-10
    US-31 Evidencias pendientes de revisión            :2026-11-09, 2026-11-12
    US-09 Puntos y estrellas acumulados                :2026-11-11, 2026-11-13
    US-32 Escuchar evidencia y resultado de la IA      :2026-11-13, 2026-11-18
    US-33 Aprobar o corregir la nota de la IA          :2026-11-17, 2026-11-19
    US-34 Comentario de retroalimentación              :2026-11-18, 2026-11-20
    US-38 Fecha límite y estado de tareas              :2026-11-19, 2026-11-21
    US-15 Puntaje de fluidez lectora                   :2026-11-20, 2026-11-25
    US-22 Puntaje de escritura                         :2026-11-26, 2026-11-27

    section Móvil · Karla
    US-02 Ingreso con PIN                              :2026-10-20, 2026-10-22
    US-03 Mensaje de PIN incorrecto                    :2026-10-22, 2026-10-28
    US-04 Cerrar sesión                                :2026-10-22, 2026-10-28
    US-05 Mapa de aventura                             :2026-10-22, 2026-10-28
    US-06 Niveles bloqueados y desbloqueados           :2026-10-29, 2026-10-30
    US-07 Detalle del nivel y tipo de reto             :2026-10-29, 2026-10-31
    US-08 Desbloquear el siguiente nivel               :2026-10-30, 2026-11-04
    US-10 Pantalla de lectura                          :2026-11-02, 2026-11-05
    US-11 Grabar la voz                                :2026-11-04, 2026-11-06
    US-17 Consigna de escritura                        :2026-11-06, 2026-11-07
    US-18 Editor de texto                              :2026-11-06, 2026-11-10
    US-19 Corrector ortográfico en vivo                :2026-11-10, 2026-11-13
    US-12 Escuchar y volver a grabar                   :2026-11-13, 2026-11-14
    US-13 Enviar la grabación a la IA de voz           :2026-11-16, 2026-11-20
    US-14 Puntaje de precisión                         :2026-11-21, 2026-11-25
    US-16 Palabras por mejorar y repetir el reto       :2026-11-24, 2026-11-26
    US-21 Enviar el texto final                        :2026-11-25, 2026-11-27

    section Cierre
    Tareas del docente, ejercicios por ciclo, racha y premios :2026-11-27, 2026-12-03
    Integración de las tres ramas en main               :2026-12-02, 2026-12-03
    README, diagramas y documentación de despliegue     :2026-12-02, 2026-12-04
    Sustentación                                        :milestone, 2026-12-03, 0d
```
