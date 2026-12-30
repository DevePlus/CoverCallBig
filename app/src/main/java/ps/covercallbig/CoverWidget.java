package ps.covercallbig;

import android.app.ActivityOptions;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.hardware.display.DisplayManager;
import android.view.Display;
import android.widget.RemoteViews;

/** زر على الشاشة الخارجية يفتح قائمة الأسماء عليها. */
public class CoverWidget extends AppWidgetProvider {

    /** معرّف الشاشة الخارجية في هواتف Galaxy Z Flip */
    private static final int COVER_DISPLAY = 1;

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        ActivityOptions options = ActivityOptions.makeBasic();
        Display cover = context.getSystemService(DisplayManager.class).getDisplay(COVER_DISPLAY);
        if (cover != null) options.setLaunchDisplayId(COVER_DISPLAY);
        Intent intent = new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent open = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT, options.toBundle());
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget);
        views.setOnClickPendingIntent(R.id.open, open);
        manager.updateAppWidget(ids, views);
    }
}
