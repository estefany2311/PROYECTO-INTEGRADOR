"""US-47 · T-264: consultas de agregación para los reportes consolidados.

Las tablas evidencia, nivel, estudiante y aula las crean los backends de Spring Boot
(Flyway) en la base Neon compartida. Django solo las LEE con SQL.

Las notas salen de las evidencias que el docente ya revisó, con la misma regla
del dashboard docente (Evaluacion.java del módulo docente):
- solo cuentan las evidencias aprobadas o corregidas (las pendientes y rechazadas no);
- la nota es la que dejó el docente (calificacion_final) o, si no la cambió, la de la IA (puntaje_ia);
- la competencia es el tipo de reto del nivel (lectura, escritura u oralidad);
- la fecha es cuando se revisó (o cuando se envió, si no tiene fecha de revisión).

Camino para saber el colegio de un alumno:
estudiante.aula_id → aula.docente_id → colegio_docentes.docente_id → colegio_docentes.colegio_id
"""
from django.db import connection

# Semáforo (los mismos rangos del dashboard del docente, US-27)
UMBRAL_VERDE = 75
UMBRAL_AMARILLO = 50

COMPETENCIAS = ['lectura', 'escritura', 'oralidad']
TABLAS_NECESARIAS = ('evidencia', 'nivel', 'estudiante', 'aula')

# Una fila por nota, con las mismas columnas que tenía la tabla evaluacion
EVALUACIONES = """(
        SELECT evi.id,
               evi.estudiante_id,
               n.tipo_reto AS competencia,
               COALESCE(evi.calificacion_final, evi.puntaje_ia) AS puntaje,
               COALESCE(evi.revisado_en, evi.creado_en) AS evaluado_en
        FROM evidencia evi
        JOIN nivel n ON n.id = evi.nivel_id
        WHERE evi.estado_revision IN ('aprobada', 'corregida')
          AND COALESCE(evi.calificacion_final, evi.puntaje_ia) IS NOT NULL
    )"""


def tablas_disponibles():
    """False si todavía no existen las tablas de Spring Boot (por ejemplo, en una base nueva)."""
    existentes = set(connection.introspection.table_names())
    return all(tabla in existentes for tabla in TABLAS_NECESARIAS)


def color_semaforo(promedio):
    if promedio is None:
        return 'sin_evaluar'
    if promedio >= UMBRAL_VERDE:
        return 'verde'
    if promedio >= UMBRAL_AMARILLO:
        return 'amarillo'
    return 'rojo'

def _periodo(desde=None, hasta=None):
    """US-49 · T-354: condición extra para las evaluaciones del periodo (fechas incluidas).

    Devuelve (sql, parametros); el sql empieza con ' AND ' para pegarlo en un ON o un WHERE.
    'hasta' incluye todo ese día: se compara con el inicio del día siguiente.
    """
    sql, parametros = '', []
    if desde is not None:
        sql += ' AND ev.evaluado_en >= %s'
        parametros.append(desde)
    if hasta is not None:
        sql += " AND ev.evaluado_en < %s::date + INTERVAL '1 day'"
        parametros.append(hasta)
    return sql, parametros

def _filtros(colegio_id=None, aula_id=None, grado=None):
    """Arma el WHERE con los filtros opcionales (siempre solo alumnos activos)."""
    condiciones, parametros = ['e.activo'], []
    if colegio_id is not None:
        condiciones.append('cd.colegio_id = %s')
        parametros.append(colegio_id)
    if aula_id is not None:
        condiciones.append('a.id = %s')
        parametros.append(aula_id)
    if grado is not None:
        condiciones.append('e.grado_id = %s')
        parametros.append(grado)
    return ' AND '.join(condiciones), parametros


def promedio_por_competencia(colegio_id=None, aula_id=None, grado=None, desde=None, hasta=None):
    """Promedio de puntaje por competencia. Siempre devuelve las 3 competencias."""
    resultado = {c: {'competencia': c, 'promedio': None, 'evaluaciones': 0, 'alumnos': 0} for c in COMPETENCIAS}
    if not tablas_disponibles():
        return list(resultado.values())

    where, parametros = _filtros(colegio_id, aula_id, grado)
    sql_periodo, parametros_periodo = _periodo(desde, hasta)
    where += sql_periodo
    parametros += parametros_periodo
    sql = f"""
        SELECT ev.competencia,
               ROUND(AVG(ev.puntaje)::numeric, 1) AS promedio,
               COUNT(*) AS evaluaciones,
               COUNT(DISTINCT ev.estudiante_id) AS alumnos
        FROM {EVALUACIONES} ev
        JOIN estudiante e ON e.id = ev.estudiante_id
        JOIN aula a ON a.id = e.aula_id
        LEFT JOIN colegio_docentes cd ON cd.docente_id = a.docente_id
        WHERE {where}
        GROUP BY ev.competencia
    """
    with connection.cursor() as cursor:
        cursor.execute(sql, parametros)
        for competencia, promedio, evaluaciones, alumnos in cursor.fetchall():
            if competencia in resultado:
                resultado[competencia].update(
                    promedio=float(promedio), evaluaciones=evaluaciones, alumnos=alumnos)
    return list(resultado.values())


def alumnos_por_semaforo(colegio_id=None, aula_id=None, grado=None, desde=None, hasta=None):
    """Cuántos alumnos activos hay en cada color, según el promedio de todas sus evaluaciones."""
    conteo = {'verde': 0, 'amarillo': 0, 'rojo': 0, 'sin_evaluar': 0}
    if not tablas_disponibles():
        return conteo

    where, parametros = _filtros(colegio_id, aula_id, grado)
        # El periodo va en el ON: así los alumnos sin notas en esas fechas siguen contando (sin evaluar)
    sql_periodo, parametros_periodo = _periodo(desde, hasta)
    sql = f"""
        SELECT e.id, AVG(ev.puntaje) AS promedio
        FROM estudiante e
        JOIN aula a ON a.id = e.aula_id
        LEFT JOIN colegio_docentes cd ON cd.docente_id = a.docente_id
        LEFT JOIN {EVALUACIONES} ev ON ev.estudiante_id = e.id{sql_periodo}
        WHERE {where}
        GROUP BY e.id
    """
    with connection.cursor() as cursor:
        cursor.execute(sql, parametros_periodo + parametros)
        for _, promedio in cursor.fetchall():
            conteo[color_semaforo(None if promedio is None else float(promedio))] += 1
    return conteo

def _numero(valor):
    return None if valor is None else float(valor)

def rendimiento_por_colegio(colegio_id=None, grado=None, desde=None, hasta=None):
    """T-266: una fila por colegio activo con alumnos, promedios por competencia y semáforo.

    Un alumno pertenece al colegio del docente de su aula (colegio_docentes).
    """
    from instituciones.models import Colegio

    colegios = Colegio.objects.filter(activo=True)
    if colegio_id is not None:
        colegios = colegios.filter(id=colegio_id)

    vacio = {'alumnos': 0, 'evaluaciones': 0, 'promedio_general': None,
             'promedios': {c: None for c in COMPETENCIAS},
             'semaforo': {'verde': 0, 'amarillo': 0, 'rojo': 0, 'sin_evaluar': 0}}
    resultado = {
        c.id: {'colegio_id': c.id, 'nombre': c.nombre, 'codigo_modular': c.codigo_modular,
               'region': c.region, **{k: (v.copy() if isinstance(v, dict) else v) for k, v in vacio.items()}}
        for c in colegios
    }
    if not resultado or not tablas_disponibles():
        return list(resultado.values())

    sql_grado = ' AND e.grado_id = %s' if grado is not None else ''
    sql_periodo, parametros_periodo = _periodo(desde, hasta)
    sql = f"""
        WITH alumnos AS (
            SELECT e.id AS estudiante_id, cd.colegio_id
            FROM estudiante e
            JOIN aula a ON a.id = e.aula_id
            JOIN colegio_docentes cd ON cd.docente_id = a.docente_id
            WHERE e.activo AND cd.colegio_id = ANY(%s){sql_grado}
        ),
        promedio_alumno AS (
            SELECT al.colegio_id, al.estudiante_id, AVG(ev.puntaje) AS promedio
            FROM alumnos al
            LEFT JOIN {EVALUACIONES} ev ON ev.estudiante_id = al.estudiante_id{sql_periodo}
            GROUP BY al.colegio_id, al.estudiante_id
        ),
        por_competencia AS (
            SELECT al.colegio_id,
                   COUNT(ev.id) AS evaluaciones,
                   ROUND(AVG(ev.puntaje)::numeric, 1) AS general,
                   ROUND((AVG(ev.puntaje) FILTER (WHERE ev.competencia = 'lectura'))::numeric, 1) AS lectura,
                   ROUND((AVG(ev.puntaje) FILTER (WHERE ev.competencia = 'escritura'))::numeric, 1) AS escritura,
                   ROUND((AVG(ev.puntaje) FILTER (WHERE ev.competencia = 'oralidad'))::numeric, 1) AS oralidad
            FROM alumnos al
            LEFT JOIN {EVALUACIONES} ev ON ev.estudiante_id = al.estudiante_id{sql_periodo}
            GROUP BY al.colegio_id
        ),
        semaforo AS (
            SELECT colegio_id,
                   COUNT(*) AS alumnos,
                   COUNT(*) FILTER (WHERE promedio >= %s) AS verde,
                   COUNT(*) FILTER (WHERE promedio >= %s AND promedio < %s) AS amarillo,
                   COUNT(*) FILTER (WHERE promedio < %s) AS rojo,
                   COUNT(*) FILTER (WHERE promedio IS NULL) AS sin_evaluar
            FROM promedio_alumno
            GROUP BY colegio_id
        )
        SELECT s.colegio_id, s.alumnos, p.evaluaciones, p.general, p.lectura, p.escritura, p.oralidad,
               s.verde, s.amarillo, s.rojo, s.sin_evaluar
        FROM semaforo s
        JOIN por_competencia p ON p.colegio_id = s.colegio_id
    """

    # Orden de los %s: colegios, grado, periodo (promedio_alumno), periodo (por_competencia), umbrales
    parametros = [list(resultado)]
    if grado is not None:
        parametros.append(grado)
    parametros += parametros_periodo * 2
    parametros += [UMBRAL_VERDE, UMBRAL_AMARILLO, UMBRAL_VERDE, UMBRAL_AMARILLO]
    with connection.cursor() as cursor:
        cursor.execute(sql, parametros)
        for (cid, alumnos, evaluaciones, general, lectura, escritura, oralidad,
             verde, amarillo, rojo, sin_evaluar) in cursor.fetchall():
            resultado[cid].update(
                alumnos=alumnos,
                evaluaciones=evaluaciones,
                promedio_general=_numero(general),
                promedios={'lectura': _numero(lectura), 'escritura': _numero(escritura),
                           'oralidad': _numero(oralidad)},
                semaforo={'verde': verde, 'amarillo': amarillo, 'rojo': rojo, 'sin_evaluar': sin_evaluar},
            )
    return list(resultado.values())



def rendimiento_por_aula(colegio_id, grado=None, desde=None, hasta=None):
    """T-268: una fila por aula del colegio, con alumnos, promedios por competencia y semáforo."""
    if not tablas_disponibles():
        return []

    sql_grado = ' AND e.grado_id = %s' if grado is not None else ''
    sql_periodo, parametros_periodo = _periodo(desde, hasta)
    sql = f"""
        WITH aulas AS (
            SELECT a.id, a.nombre, a.docente_id
            FROM aula a
            JOIN colegio_docentes cd ON cd.docente_id = a.docente_id
            WHERE cd.colegio_id = %s
        ),
        alumnos AS (
            SELECT e.id AS estudiante_id, e.aula_id
            FROM estudiante e
            JOIN aulas au ON au.id = e.aula_id
            WHERE e.activo{sql_grado}
        ),
        promedio_alumno AS (
            SELECT al.aula_id, al.estudiante_id, AVG(ev.puntaje) AS promedio
            FROM alumnos al
            LEFT JOIN {EVALUACIONES} ev ON ev.estudiante_id = al.estudiante_id{sql_periodo}
            GROUP BY al.aula_id, al.estudiante_id
        ),
        por_competencia AS (
            SELECT al.aula_id,
                   COUNT(ev.id) AS evaluaciones,
                   ROUND(AVG(ev.puntaje)::numeric, 1) AS general,
                   ROUND((AVG(ev.puntaje) FILTER (WHERE ev.competencia = 'lectura'))::numeric, 1) AS lectura,
                   ROUND((AVG(ev.puntaje) FILTER (WHERE ev.competencia = 'escritura'))::numeric, 1) AS escritura,
                   ROUND((AVG(ev.puntaje) FILTER (WHERE ev.competencia = 'oralidad'))::numeric, 1) AS oralidad
            FROM alumnos al
            LEFT JOIN {EVALUACIONES} ev ON ev.estudiante_id = al.estudiante_id{sql_periodo}
            GROUP BY al.aula_id
        ),
        semaforo AS (
            SELECT aula_id,
                   COUNT(*) AS alumnos,
                   COUNT(*) FILTER (WHERE promedio >= %s) AS verde,
                   COUNT(*) FILTER (WHERE promedio >= %s AND promedio < %s) AS amarillo,
                   COUNT(*) FILTER (WHERE promedio < %s) AS rojo,
                   COUNT(*) FILTER (WHERE promedio IS NULL) AS sin_evaluar
            FROM promedio_alumno
            GROUP BY aula_id
        )
        SELECT au.id, au.nombre, au.docente_id,
               COALESCE(s.alumnos, 0), COALESCE(p.evaluaciones, 0),
               p.general, p.lectura, p.escritura, p.oralidad,
               COALESCE(s.verde, 0), COALESCE(s.amarillo, 0), COALESCE(s.rojo, 0), COALESCE(s.sin_evaluar, 0)
        FROM aulas au
        LEFT JOIN semaforo s ON s.aula_id = au.id
        LEFT JOIN por_competencia p ON p.aula_id = au.id
        ORDER BY au.nombre
    """
    with connection.cursor() as cursor:
        # Orden de los %s: colegio, grado, periodo (promedio_alumno), periodo (por_competencia), umbrales
        parametros = [colegio_id] + ([grado] if grado is not None else []) + parametros_periodo * 2
        cursor.execute(sql, parametros + [UMBRAL_VERDE, UMBRAL_AMARILLO, UMBRAL_VERDE, UMBRAL_AMARILLO])
        filas = cursor.fetchall()

    # Nombres de los docentes (tabla usuarios de Django)
    from usuarios.models import Usuario
    docentes = {u.id: (u.get_full_name() or u.username)
                for u in Usuario.objects.filter(id__in=[f[2] for f in filas])}

    return [
        {
            'aula_id': aula_id,
            'nombre': nombre,
            'docente': docentes.get(docente_id),
            'alumnos': alumnos,
            'evaluaciones': evaluaciones,
            'promedio_general': _numero(general),
            'promedios': {'lectura': _numero(lectura), 'escritura': _numero(escritura),
                          'oralidad': _numero(oralidad)},
            'semaforo': {'verde': verde, 'amarillo': amarillo, 'rojo': rojo, 'sin_evaluar': sin_evaluar},
        }
        for (aula_id, nombre, docente_id, alumnos, evaluaciones, general, lectura, escritura, oralidad,
             verde, amarillo, rojo, sin_evaluar) in filas
    ]



# =====================================================================
# US-48 · Mapa de calor: desempeño por zona y competencia (T-349)
# =====================================================================
AGRUPACIONES = ('region', 'provincia')
SIN_PROVINCIA = 'Sin provincia'


def _zona_de(colegio, agrupar):
    """Nombre de la zona de un colegio: 'Cusco' o 'Cusco / Quispicanchi'."""
    if agrupar == 'region':
        return colegio.region
    return f'{colegio.region} / {colegio.provincia or SIN_PROVINCIA}'


def desempeno_por_zona(agrupar='region', grado=None, desde=None, hasta=None):
    """T-349: promedio de cada competencia por zona (región o provincia) de los colegios activos.

    Un alumno pertenece al colegio del docente de su aula (colegio_docentes).
    Las zonas con colegios pero sin evaluaciones aparecen con los promedios en None.
    """
    if agrupar not in AGRUPACIONES:
        raise ValueError(f'agrupar debe ser una de {AGRUPACIONES}')

    from instituciones.models import Colegio

    # 1) Todas las zonas con al menos un colegio activo (aunque no tengan evaluaciones)
    resultado = {}
    for colegio in Colegio.objects.filter(activo=True):
        zona = _zona_de(colegio, agrupar)
        fila = resultado.setdefault(zona, {
            'zona': zona, 'region': colegio.region, 'colegios': 0, 'alumnos': 0, 'evaluaciones': 0,
            'promedio_general': None, 'promedios': {c: None for c in COMPETENCIAS},
        })
        fila['colegios'] += 1

    if not resultado or not tablas_disponibles():
        return sorted(resultado.values(), key=lambda f: f['zona'])

    # 2) Promedios por zona, calculados en la base de datos
    if agrupar == 'region':
        campo_zona = 'c.region'
    else:
        campo_zona = "c.region || ' / ' || COALESCE(NULLIF(c.provincia, ''), %s)"

    condiciones, parametros = ['e.activo', 'c.activo'], []
    if agrupar == 'provincia':
        parametros.append(SIN_PROVINCIA)
    if grado is not None:
        condiciones.append('e.grado_id = %s')
        parametros.append(grado)

    sql_periodo, parametros_periodo = _periodo(desde, hasta)
    parametros += parametros_periodo
    sql = f"""
        WITH alumnos AS (
            SELECT DISTINCT e.id AS estudiante_id, {campo_zona} AS zona
            FROM estudiante e
            JOIN aula a ON a.id = e.aula_id
            JOIN colegio_docentes cd ON cd.docente_id = a.docente_id
            JOIN colegios c ON c.id = cd.colegio_id
            WHERE {' AND '.join(condiciones)}
        )
        SELECT al.zona,
               COUNT(DISTINCT al.estudiante_id) AS alumnos,
               COUNT(ev.id) AS evaluaciones,
               ROUND(AVG(ev.puntaje)::numeric, 1) AS general,
               ROUND((AVG(ev.puntaje) FILTER (WHERE ev.competencia = 'lectura'))::numeric, 1) AS lectura,
               ROUND((AVG(ev.puntaje) FILTER (WHERE ev.competencia = 'escritura'))::numeric, 1) AS escritura,
               ROUND((AVG(ev.puntaje) FILTER (WHERE ev.competencia = 'oralidad'))::numeric, 1) AS oralidad
        FROM alumnos al
        LEFT JOIN {EVALUACIONES} ev ON ev.estudiante_id = al.estudiante_id{sql_periodo}
        GROUP BY al.zona
    """
    with connection.cursor() as cursor:
        cursor.execute(sql, parametros)
        for zona, alumnos, evaluaciones, general, lectura, escritura, oralidad in cursor.fetchall():
            if zona in resultado:
                resultado[zona].update(
                    alumnos=alumnos,
                    evaluaciones=evaluaciones,
                    promedio_general=_numero(general),
                    promedios={'lectura': _numero(lectura), 'escritura': _numero(escritura),
                               'oralidad': _numero(oralidad)},
                )
    return sorted(resultado.values(), key=lambda f: f['zona'])