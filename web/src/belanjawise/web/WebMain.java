package belanjawise.web;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;

/**
 * Starts the BelanjaWise web app. Uses the same data/ folder and config.txt as the console version,
 * so run it from the project folder. Usage: WebMain [port] (default 8080).
 */
public class WebMain {

    /** Program entry point for the web version. */
    public static void main(String[] args) throws Exception {
        int port = 8080;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.out.println("Port must be a number; using 8080.");
            }
        }
        WebLedger ledger = new WebLedger("data", "config.txt");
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
        System.out.println("First run: log in as admin / admin123, or register a member account.");
        System.out.println("Press Ctrl+C to stop.");
    }

    /** This computer's address on the local network, or null. */
    private static String lanAddress() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
                    continue;
                }
                Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress a = addresses.nextElement();
                    if (a instanceof Inet4Address && a.isSiteLocalAddress()) {
                        return a.getHostAddress();
                    }
                }
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }
}
