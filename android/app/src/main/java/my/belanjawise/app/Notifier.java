package my.belanjawise.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/**
 * The app's own phone notifications: "Saved: -RM12.50 Food" after a payment was recorded (with the
 * budget warning when there is one), and "Log in again" when the server no longer knows the login.
 */
final class Notifier {

    private static final String CHANNEL = "payments";
    private static final int SAVED_ID = 1;
    private static final int LOGIN_ID = 2;
    /** Don't repeat the login reminder more often than this. */
    private static final long LOGIN_REMINDER_MS = 6L * 60 * 60 * 1000;

    private Notifier() {
    }

    /** Shows what the server saved. */
    static void saved(Context context, String title, String message) {
        show(context, SAVED_ID, context.getString(R.string.saved, title), message);
    }

    /** Asks the user to open the app and log in (at most every few hours). */
    static void loginNeeded(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("notifier", Context.MODE_PRIVATE);
        long now = System.currentTimeMillis();
        if (now - prefs.getLong("login", 0) < LOGIN_REMINDER_MS) {
            return;
        }
        prefs.edit().putLong("login", now).apply();
        show(context, LOGIN_ID, context.getString(R.string.login_title),
                context.getString(R.string.login_text, Outbox.size(context)));
    }

    /** Removes the login reminder (after the user logged in). */
    static void clearLogin(Context context) {
        manager(context).cancel(LOGIN_ID);
        context.getSharedPreferences("notifier", Context.MODE_PRIVATE).edit().remove("login").apply();
    }

    private static void show(Context context, int id, String title, String text) {
        NotificationManager manager = manager(context);
        manager.createNotificationChannel(new NotificationChannel(CHANNEL, context.getString(R.string.channel),
                NotificationManager.IMPORTANCE_DEFAULT));
        Intent open = new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent tap = PendingIntent.getActivity(context, id, open, PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(tap)
                .setAutoCancel(true)
                .build();
        try {
            manager.notify(id, n);
        } catch (SecurityException notAllowed) {
            // the user turned the app's notifications off: the payment is still saved
        }
    }

    private static NotificationManager manager(Context context) {
        return context.getSystemService(NotificationManager.class);
    }
}
