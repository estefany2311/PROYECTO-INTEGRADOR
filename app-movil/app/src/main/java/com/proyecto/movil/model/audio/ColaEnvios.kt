package com.proyecto.movil.model.audio

import android.content.Context
import com.proyecto.movil.model.LecturaNivel
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

// T-419: grabaciones que se enviarán solas cuando haya internet; en las pruebas se usa una versión falsa
interface IColaEnvios {
    fun programar(estudianteId: Long, nivelId: Int, lecturaId: Long)

    // Con origen ("lectura" o "fragmento"); por defecto va como lectura
    fun programar(estudianteId: Long, nivelId: Int, lecturaId: Long, origen: String) =
        programar(estudianteId, nivelId, lecturaId)

    // Con la tarea abierta desde la pestaña Tareas (null desde el mapa)
    fun programar(estudianteId: Long, nivelId: Int, lecturaId: Long, origen: String, asignacionId: Long?) =
        programar(estudianteId, nivelId, lecturaId, origen)

    fun cancelar(estudianteId: Long, nivelId: Int)
}

class ColaEnviosWorkManager(context: Context) : IColaEnvios {

    private val trabajos = WorkManager.getInstance(context.applicationContext)

    override fun programar(estudianteId: Long, nivelId: Int, lecturaId: Long) =
        programar(estudianteId, nivelId, lecturaId, LecturaNivel.ORIGEN_LECTURA)

    override fun programar(estudianteId: Long, nivelId: Int, lecturaId: Long, origen: String) =
        programar(estudianteId, nivelId, lecturaId, origen, null)

    override fun programar(estudianteId: Long, nivelId: Int, lecturaId: Long, origen: String, asignacionId: Long?) {
        val pedido = OneTimeWorkRequestBuilder<EnvioPendienteWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .setInputData(workDataOf(
                EnvioPendienteWorker.ESTUDIANTE to estudianteId,
                EnvioPendienteWorker.NIVEL to nivelId,
                EnvioPendienteWorker.LECTURA to lecturaId,
                EnvioPendienteWorker.ORIGEN to origen,
                EnvioPendienteWorker.ASIGNACION to (asignacionId ?: EnvioPendienteWorker.SIN_TAREA)
            ))
            .build()
        // Una sola por niño y nivel: si vuelve a grabar, la nueva reemplaza a la anterior
        trabajos.enqueueUniqueWork(nombre(estudianteId, nivelId), ExistingWorkPolicy.REPLACE, pedido)
    }

    override fun cancelar(estudianteId: Long, nivelId: Int) {
        trabajos.cancelUniqueWork(nombre(estudianteId, nivelId))
    }

    private fun nombre(estudianteId: Long, nivelId: Int) = "envio_est_${estudianteId}_nivel_$nivelId"
}
