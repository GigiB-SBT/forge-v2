package com.forgev2.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

public class ForgeWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId);
        }
    }

    public static void updateAll(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        ComponentName cn = new ComponentName(context, ForgeWidgetProvider.class);
        int[] ids = mgr.getAppWidgetIds(cn);
        for (int id : ids) {
            updateWidget(context, mgr, id);
        }
    }

    private static PendingIntent makeLaunchIntent(Context context, String goTarget, int reqCode) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.setAction("com.forgev2.app.OPEN_" + goTarget.toUpperCase());
        intent.putExtra("go", goTarget);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(context, reqCode, intent, flags);
    }

    private static int coverForType(String bgType) {
        if ("follow".equals(bgType)) return R.drawable.widget_cover_follow;
        if ("bw".equals(bgType)) return R.drawable.widget_cover_bw;
        if ("yoga".equals(bgType)) return R.drawable.widget_cover_yoga;
        if ("sport".equals(bgType)) return R.drawable.widget_cover_sport;
        return R.drawable.widget_cover_kb;
    }

    private static void updateWidget(Context context, AppWidgetManager mgr, int widgetId) {
        SharedPreferences prefs = context.getSharedPreferences("forge_widget", Context.MODE_PRIVATE);
        String title = prefs.getString("title", "Pronto per allenarti");
        String week = prefs.getString("week", "0/4 gg · 0'");
        String bgType = prefs.getString("bgType", "kb");
        int progress = prefs.getInt("progress", -1);

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.forge_widget);
        views.setImageViewResource(R.id.widget_bg_img, coverForType(bgType));
        views.setTextViewText(R.id.widget_title, title);
        views.setTextViewText(R.id.widget_week, week);
        if (progress >= 0) {
            views.setViewVisibility(R.id.widget_progress, android.view.View.VISIBLE);
            views.setProgressBar(R.id.widget_progress, 100, Math.min(100, progress), false);
        } else {
            views.setViewVisibility(R.id.widget_progress, android.view.View.GONE);
        }

        views.setOnClickPendingIntent(R.id.widget_root, makeLaunchIntent(context, "oggi", 10));
        views.setOnClickPendingIntent(R.id.btn_follow, makeLaunchIntent(context, "follow", 11));
        views.setOnClickPendingIntent(R.id.btn_walk, makeLaunchIntent(context, "walk", 12));
        views.setOnClickPendingIntent(R.id.btn_mattino, makeLaunchIntent(context, "mattino", 13));
        views.setOnClickPendingIntent(R.id.btn_sera, makeLaunchIntent(context, "sera", 14));
        views.setOnClickPendingIntent(R.id.btn_respiro, makeLaunchIntent(context, "respiro", 15));
        views.setOnClickPendingIntent(R.id.btn_daily, makeLaunchIntent(context, "daily", 16));
        views.setOnClickPendingIntent(R.id.btn_train, makeLaunchIntent(context, "train", 17));
        views.setOnClickPendingIntent(R.id.btn_oggi, makeLaunchIntent(context, "oggi", 18));

        mgr.updateAppWidget(widgetId, views);
    }
}
