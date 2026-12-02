"""Pendientes del Inicio: lo que al admin le falta resolver en la plataforma.

Revisa colegios, docentes, libros y reglas de la IA. Cada punto sale como
'pendiente' (con la pantalla donde se arregla) o como 'listo'.
"""
from catalogo.models import Lectura, RecursoOficial
from configuracion.models import ConfiguracionEvaluacion, ConfiguracionOrtografia, ReglaPuntuacion
from instituciones.models import Colegio
from usuarios.models import Usuario

GRADOS = range(1, 7)


def _grados(numeros):
    """[1, 3, 5] → '1.°, 3.° y 5.°'"""
    textos = [f'{n}.°' for n in sorted(numeros)]
    return textos[0] if len(textos) == 1 else ', '.join(textos[:-1]) + ' y ' + textos[-1]


def _nombres(textos):
    """Hasta 3 nombres y 'y N más'."""
    textos = list(textos)
    if len(textos) <= 3:
        return ', '.join(textos)
    return ', '.join(textos[:3]) + f' y {len(textos) - 3} más'


def _plural(n, singular, plural):
    return f'{n} {singular if n == 1 else plural}'


def pendiente(clave, titulo, detalle, pagina, accion):
    return {'clave': clave, 'estado': 'pendiente', 'titulo': titulo, 'detalle': detalle,
            'pagina': pagina, 'accion': accion}


def listo(clave, titulo, detalle):
    return {'clave': clave, 'estado': 'listo', 'titulo': titulo, 'detalle': detalle,
            'pagina': '', 'accion': ''}


def revisar_docentes():
    docentes = Usuario.objects.filter(rol__nombre='DOCENTE', is_active=True)
    if not docentes.exists():
        return pendiente('docentes', 'No hay docentes activos', 'Crea las cuentas de los docentes.',
                         'docentes', 'Crear docente')
    sin_colegio = docentes.filter(asignacion_colegio__isnull=True).order_by('first_name', 'username')
    if sin_colegio.exists():
        nombres = [d.get_full_name() or d.username for d in sin_colegio]
        return pendiente('docentes', _plural(len(nombres), 'docente sin colegio', 'docentes sin colegio'),
                         f'{_nombres(nombres)}: asígnalos a un colegio.', 'colegios', 'Asignar')
    return listo('docentes', 'Todos los docentes tienen colegio',
                 _plural(docentes.count(), 'docente activo', 'docentes activos') + ' asignados.')


def revisar_colegios():
    colegios = Colegio.objects.filter(activo=True)
    if not colegios.exists():
        return pendiente('colegios', 'No hay colegios activos', 'Registra los colegios de la plataforma.',
                         'colegios', 'Registrar')
    sin_docentes = colegios.filter(asignaciones__isnull=True).order_by('nombre')
    if sin_docentes.exists():
        nombres = [c.nombre for c in sin_docentes]
        return pendiente('colegios', _plural(len(nombres), 'colegio sin docentes', 'colegios sin docentes'),
                         f'{_nombres(nombres)} todavía no tiene docentes.', 'colegios', 'Ver colegios')
    return listo('colegios', 'Todos los colegios tienen docentes',
                 _plural(colegios.count(), 'colegio activo', 'colegios activos') + '.')


def revisar_libros():
    libros = RecursoOficial.objects.all()
    if not libros.exists():
        return pendiente('libros', 'No hay libros para los docentes',
                         'Trae los libros oficiales con «Actualizar catálogo».', 'catalogo', 'Ir al catálogo')
    con_libro = set(libros.filter(activo=True, grado__isnull=False).values_list('grado', flat=True))
    faltan = [g for g in GRADOS if g not in con_libro]
    if faltan:
        return pendiente('libros', f'Sin libro activo en {_grados(faltan)} grado',
                         'Los docentes de ese grado no tienen de dónde sacar lecturas.', 'catalogo', 'Activar')
    activos = libros.filter(activo=True).count()
    return listo('libros', f'Los {activos} libros están activos' if activos == libros.count()
                 else 'Hay un libro activo en cada grado',
                 'Los docentes de 1.° a 6.° ya pueden sacar lecturas.')


def revisar_evaluacion():
    sin_voz = [g for g in GRADOS if g not in set(ConfiguracionEvaluacion.objects.values_list('grado', flat=True))]
    if sin_voz:
        return pendiente('evaluacion', f'Falta la evaluación de voz de {_grados(sin_voz)} grado',
                         'La IA no sabe qué tan exigente ser en ese grado.', 'configuracion', 'Configurar')
    sin_ortografia = [g for g in GRADOS
                      if g not in set(ConfiguracionOrtografia.objects.values_list('grado', flat=True))]
    if sin_ortografia:
        return pendiente('evaluacion', f'Falta la ortografía de {_grados(sin_ortografia)} grado',
                         'La IA no sabe cómo revisar la escritura en ese grado.', 'ortografia', 'Configurar')
    return listo('evaluacion', 'Evaluación con IA configurada', 'Voz y ortografía tienen reglas en los 6 grados.')


def revisar_puntos():
    tipos = dict(Lectura.TIPOS_RETO)
    sin_regla = [nombre for clave, nombre in tipos.items()
                 if clave not in set(ReglaPuntuacion.objects.values_list('tipo_reto', flat=True))]
    if sin_regla:
        return pendiente('puntos', 'Faltan reglas de puntos y estrellas',
                         f'Sin regla: {_nombres(n.lower() for n in sin_regla)}.', 'puntuacion', 'Configurar')
    return listo('puntos', 'Puntos y estrellas listos', 'Hay reglas para los 3 tipos de reto.')


def revisar():
    """Todos los puntos; primero los pendientes."""
    puntos = [revisar_docentes(), revisar_colegios(), revisar_libros(), revisar_evaluacion(), revisar_puntos()]
    puntos.sort(key=lambda p: p['estado'] != 'pendiente')
    return {'pendientes': sum(p['estado'] == 'pendiente' for p in puntos), 'puntos': puntos}
