package com.proyecto.usuario.estudiante.config;

import com.proyecto.usuario.estudiante.model.ReglaDesbloqueo;
import com.proyecto.usuario.estudiante.repository.ReglaDesbloqueoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// Regla para completar un nivel: la que configuró el admin en reglas_desbloqueo (Daniela).
// Sin fila o si la consulta falla, la de siempre: las estrellas mínimas de la configuración (1) y 0 puntos
@Component
public class ReglasReto {

    private static final Logger log = LoggerFactory.getLogger(ReglasReto.class);

    private final ReglaDesbloqueoRepository reglas;
    private final ReglaDesbloqueo porDefecto;

    public ReglasReto(ReglaDesbloqueoRepository reglas,
                      @Value("${estudiante.reto.estrellas-minimas:1}") int estrellasMinimas) {
        this.reglas = reglas;
        this.porDefecto = new ReglaDesbloqueo(estrellasMinimas, 0);
    }

    public ReglaDesbloqueo de(int nivelId) {
        try {
            return reglas.delNivel(nivelId).orElseGet(() -> {
                log.warn("El nivel {} no tiene regla de desbloqueo; se usa {} estrella(s) y 0 puntos",
                        nivelId, porDefecto.estrellasMinimas());
                return porDefecto;
            });
        } catch (RuntimeException e) {
            log.warn("No se pudo leer la regla de desbloqueo del nivel {}; se usa {} estrella(s) y 0 puntos: {}",
                    nivelId, porDefecto.estrellasMinimas(), e.getMessage());
            return porDefecto;
        }
    }

    public boolean aprueba(int nivelId, int estrellas, int puntos) {
        return de(nivelId).aprueba(estrellas, puntos);
    }
}
