package com.forgev2.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class ForgeWalkAlarmReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "forge_alerts";

    @Override
    public void onReceive(Context context, Intent intent) {
        int targetMin = intent != null ? intent.getIntExtra("targetMin", 30) : 30;
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID,
                "Avvisi Allenamento FORGE",
                NotificationManager.IMPORTANCE_HIGH
            );
            ch.enableVibration(true);
            ch.setVibrationPattern(new long[]{0, 250, 120, 250});
            nm.createNotificationChannel(ch);
        }

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.putExtra("go", "oggi");
        openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(
            context,
            901,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification.Builder nb = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? new Notification.Builder(context, CHANNEL_ID)
            : new Notification.Builder(context);

        Notification notif = nb
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Camminata: " + targetMin + " minuti raggiunti!")
            .setContentText("Ottimo lavoro! Obiettivo completato su FORGE v2.")
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build();

        nm.notify(901, notif);
    }
}
