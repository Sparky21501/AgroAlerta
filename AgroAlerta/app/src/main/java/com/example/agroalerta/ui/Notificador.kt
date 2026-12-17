
package com.example.agroalerta.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.agroalerta.MainActivity
import com.example.agroalerta.data.Alerta

object Notificador {
    private const val CANAL = "alertas_agroalerta"

    private fun crearCanal(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CANAL) == null) {
                val canal = NotificationChannel(CANAL, "Alertas del predio", NotificationManager.IMPORTANCE_HIGH)
                canal.description = "Avisos de heladas, fugas, nivel de agua y sensores"
                nm.createNotificationChannel(canal)
            }
        }
    }

    private fun puedeNotificar(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    private fun mostrar(ctx: Context, id: Int, titulo: String, texto: String) {
        if (!puedeNotificar(ctx)) return
        crearCanal(ctx)
        val intent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            ctx, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, CANAL)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        NotificationManagerCompat.from(ctx).notify(id, n)
    }

    fun alerta(ctx: Context, a: Alerta) {
        val prefijo = if (a.severidad == "CRITICA") "Alerta crítica" else "Alerta"
        mostrar(
            ctx, a.id.hashCode(),
            "$prefijo · Cuartel ${a.cuartel}",
            "${a.titulo}. Valor ${a.valor} (umbral ${a.umbral})."
        )
    }

    fun prueba(ctx: Context, mensaje: String) =
        mostrar(ctx, 1, "AgroAlerta · aviso de prueba", mensaje)
}