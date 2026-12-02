package com.proyecto.movil.model

// Fase 4 (GET /api/estudiante/premios): hojitas de eucalipto, racha, desafíos del día, cofre,
// insignias de racha y protector. nuevas: insignias ganadas en esta consulta
data class Premios(
    val hojas: Int,
    val racha: Int,
    val practicoHoy: Boolean,
    val protectores: Int,
    val precioProtector: Int,
    val desafios: List<Desafio>?,
    val cofre: Cofre?,
    val insignias: List<Insignia>?,
    val nuevas: List<String>?
) {
    val desafiosCompletos: Boolean get() = !desafios.isNullOrEmpty() && desafios.all { it.completo }
    val puedeComprarProtector: Boolean get() = protectores == 0 && hojas >= precioProtector
}

data class Desafio(val clave: String, val titulo: String?, val avance: Int, val meta: Int, val completo: Boolean)

// disponible: cumplió los 3 desafíos de hoy; abierto: ya lo abrió hoy
data class Cofre(val disponible: Boolean, val abierto: Boolean, val hojas: Int)

data class Insignia(val clave: String, val titulo: String?, val dias: Int, val hojas: Int, val ganada: Boolean, val ganadaEl: String?)

// Al abrir el cofre o comprar un protector. nuevo = false: ya estaba hecho (no se entrega dos veces)
data class CompraPremio(val nuevo: Boolean, val hojasGanadas: Int, val hojas: Int, val protectores: Int)

sealed class ResultadoCompra {
    data class Exito(val compra: CompraPremio) : ResultadoCompra()
    data class Rechazo(val mensaje: String) : ResultadoCompra()   // 409: le faltan desafíos u hojitas
    object SinConexion : ResultadoCompra()
}
