package com.proyecto.usuario.estudiante.dto;

// Respuesta al abrir el cofre o comprar un protector. hojasGanadas: lo que dio el cofre (0 si ya estaba abierto);
// nuevo = false si ya se había hecho antes (no se entrega dos veces)
public record CompraPremioResponse(boolean nuevo, int hojasGanadas, int hojas, int protectores) {}
