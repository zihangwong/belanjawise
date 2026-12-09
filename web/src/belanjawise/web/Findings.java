package belanjawise.web;

/**
 * Runs groups of detectors over one user's data and returns what they found, most important first:
 * the records to check on the Transactions page, and later the blind spots on the Insights page.
 */
public final class Findings {

    private Findings() {
    }

    /** Records that may be wrong: possible duplicates and transfers or incomes of the wrong type. */
    public static Finding[] review(UserData d, String lang) {
        return run(new Detector[] {new DuplicateDetector(), new TransferCheckDetector()}, d, lang);
    }

    /** Blind spots: small payments that add up, unusual payments, slow creep and habits above usual. */
    public static Finding[] blindSpots(UserData d, String lang) {
        return run(new Detector[] {new SmallLeaksDetector(), new SpikeDetector(), new TrendDetectors.Creep(),
            new TrendDetectors.Habit()}, d, lang);
    }

    /** Everything worth the user's attention, most important first (the home page shows the first few). */
    public static Finding[] alerts(UserData d, String lang) {
        return run(new Detector[] {new PlanDetectors.Income(), new PlanDetectors.Budgets(), new DuplicateDetector(),
            new TransferCheckDetector(), new SubscriptionWatch(), new TrendDetectors.Habit(), new SpikeDetector(),
            new SmallLeaksDetector(), new TrendDetectors.Creep()}, d, lang);
    }

    /**
     * Runs each detector and joins their findings, leaving out the ones this user already answered,
     * sorted by level (alerts first), then by the money at stake.
     */
    public static Finding[] run(Detector[] detectors, UserData d, String lang) {
        Finding[][] parts = new Finding[detectors.length][];
        int total = 0;
        for (int i = 0; i < detectors.length; i++) {
            parts[i] = detectors[i].detect(d, lang);
            total += parts[i].length;
        }
        Finding[] all = new Finding[total];
        int n = 0;
        for (int i = 0; i < parts.length; i++) {
            for (int j = 0; j < parts[i].length; j++) {
                if (!d.dismissed(parts[i][j].key)) {
                    all[n++] = parts[i][j];
                }
            }
        }
        Finding[] kept = new Finding[n];
        for (int i = 0; i < n; i++) {
            kept[i] = all[i];
        }
        sort(kept);
        return kept;
    }

    /** Sorts in place: higher level first, then more money at stake first (insertion sort, stable). */
    static void sort(Finding[] list) {
        for (int i = 1; i < list.length; i++) {
            Finding key = list[i];
            int j = i - 1;
            while (j >= 0 && before(key, list[j])) {
                list[j + 1] = list[j];
                j--;
            }
            list[j + 1] = key;
        }
    }

    private static boolean before(Finding a, Finding b) {
        return a.level > b.level || (a.level == b.level && a.impactSen > b.impactSen);
    }
}
