package belanjawise;

import java.util.Scanner;

/** Starts BelanjaWise. Data is kept in ./data and the AI settings in ./config.txt. */
public class Main {

    /** Program entry point. */
    public static void main(String[] args) {
        new App(new Scanner(System.in), "data", "config.txt").run();
    }
}
