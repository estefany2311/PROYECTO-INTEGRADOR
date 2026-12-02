package com.proyecto.usuario.estudiante.dto;

import java.time.LocalDate;
import java.util.List;

// Fase 4: hojitas, racha, desafíos del día, cofre, insignias y protector.
// nuevas: claves de las insignias que se ganaron en esta consulta (para celebrar)
public record PremiosResponse(
        int hojas,
        int racha,
        boolean practicoHoy,
        int protectores,
        int precioProtector,
        List<Desafio> desafios,
        Cofre cofre,
        List<Insignia> insignias,
        List<String> nuevas
) {
    public record Desafio(String clave, String titulo, int avance, int meta, boolean completo) {}

    // disponible: cumplió los 3 desafíos de hoy; abierto: ya lo abrió hoy
    public record Cofre(boolean disponible, boolean abierto, int hojas) {}

    public record Insignia(String clave, String titulo, int dias, int hojas, boolean ganada, LocalDate ganadaEl) {}
}
