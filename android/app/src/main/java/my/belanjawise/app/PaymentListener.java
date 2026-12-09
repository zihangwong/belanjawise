package my.belanjawise.app;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import belanjawise.BankNotification;
import belanjawise.PaymentApp;

import java.time.Instant;
import java.time.ZoneId;

/**
 * Runs in the background once the user allows BelanjaWise to read notifications. For every
 * recognized payment alert from a supported app, it queues the title and text and sends them to
 * the server. Bank alerts must describe a completed payment before they leave the phone.
 */
public class PaymentListener extends NotificationListenerService {

    /** Payments are dated in Malaysian time, like the server. */
    private static final ZoneId MALAYSIA = ZoneId.of("Asia/Kuala_Lumpur");

    /** Sends anything still waiting as soon as the phone connects the listener. */
    @Override
    public void onListenerConnected() {
        Uploader.flush(this);
    }

    /** Looks at one new or updated notification. */
    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        String app = PaymentApps.codeFor(sbn.getPackageName());
        if (app == null) {
            return;
        }
        Notification n = sbn.getNotification();
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) {
            return; // "3 new notifications": the single ones come separately
        }
        String text = textOf(n);
        boolean payment = PaymentApp.isBank(app) ? BankNotification.looksCompleted(text) : PaymentApps.hasAmount(text);
        if (!payment) {
            return;
        }
        long when = n.when > 0 ? n.when : sbn.getPostTime();
        String date = Instant.ofEpochMilli(when).atZone(MALAYSIA).toLocalDate().toString();
        String fingerprint = sbn.getPackageName() + "|" + sbn.getKey() + "|" + n.when + "|" + text;
        if (Outbox.add(this, fingerprint, text, date, app)) {
            Uploader.flush(this);
        }
    }

    /** The notification's title and its longest text, on two lines. */
    static String textOf(Notification n) {
        Bundle extras = n.extras;
        if (extras == null) {
            return "";
        }
        String title = str(extras.getCharSequence(Notification.EXTRA_TITLE));
        String big = str(extras.getCharSequence(Notification.EXTRA_BIG_TEXT));
        String text = big.isEmpty() ? str(extras.getCharSequence(Notification.EXTRA_TEXT)) : big;
        if (title.isEmpty()) {
            return text;
        }
        return text.isEmpty() ? title : title + "\n" + text;
    }

    private static String str(CharSequence s) {
        return s == null ? "" : s.toString().trim();
    }
}
