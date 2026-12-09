package belanjawise.web;

import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;

/**
 * Starts the BelanjaWise web app. Uses the same data/ folder and config.txt as the console version,
 * so run it from the project folder. Usage: WebMain [port]. Without a port argument it uses the PORT
 * environment variable (set by cloud hosts such as Render), else 8080.
 *
 * Environment variables for a public server: ADMIN_PASSWORD (first-run admin password) and
 * PUBLIC_DEMO=true (shows a "demo, don't enter real data" notice on the login page). With SUPABASE_URL
 * and SUPABASE_SECRET_KEY the data is also kept in Supabase and survives restarts (see SupabaseSync).
 */
public class WebMain {

    /** Program entry point for the web version. */
    public static void main(String[] args) throws Exception {
        int port = 8080;
        String wanted = args.length > 0 ? args[0] : System.getenv("PORT");
        if (wanted != null && !wanted.isBlank()) {
            try {
                port = Integer.parseInt(wanted.trim());
            } catch (NumberFormatException e) {
                System.out.println("Port must be a number; using 8080.");
            }
        }
        SupabaseSync cloud = SupabaseSync.fromEnvironment("data");
        if (cloud != null) {
            System.out.println("Data is kept in Supabase: " + cloud.describe());
        }
        WebLedger ledger = new WebLedger("data", "config.txt", cloud);
        if (ledger.skippedLines() > 0) {
            System.out.println("Skipped " + ledger.skippedLines() + " bad data line(s).");
        }
        new WebServer(ledger).start(port);
        System.out.println("BelanjaWise web app is running.");
        System.out.println("  On this computer:      http://localhost:" + port);
        String lan = lanAddress();
        if (lan != null) {
            System.out.println("  On a phone (same Wi-Fi): http://" + lan + ":" + port);
        }
        if (System.getenv("ADMIN_PASSWORD") == null) {
            System.out.println("First run: log in as admin / admin123, or register a member account.");
        } else {
            System.out.println("First run: the admin password is the ADMIN_PASSWORD setting.");
        }
        System.out.println("Press Ctrl+C to stop.");
    }

    /**
     * This computer's address on the local network, or null. Connecting a UDP socket only picks the
     * route out of this computer; no packet is sent.
     */
    private static String lanAddress() {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.connect(InetAddress.getByName("8.8.8.8"), 10002);
            InetAddress a = socket.getLocalAddress();
            return a instanceof Inet4Address && a.isSiteLocalAddress() ? a.getHostAddress() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
