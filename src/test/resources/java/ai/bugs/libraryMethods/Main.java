import java.util.Random;

public class Main {
    static boolean result;
    static boolean result2;
    static int result3;
    static int result4;
    static String result5;
    static boolean result6;
    static int result7;
    static int result8;
    static double result9;
    static int result10;

    public static void main(String[] args) {
        long start = System.nanoTime();                     // threw UnsupportedOperationException
        result = Double.isNaN(0.0 / 0.0);                   // threw
        result2 = Boolean.valueOf("true");                  // threw
        result3 = Integer.max(3, 7);
        result4 = Integer.compare(1, 2);
        result5 = String.valueOf(42);                       // was unknown
        Random random = new Random();
        int dice = random.nextInt(6);                       // threw
        result6 = dice < 6;
        result7 = Integer.parseInt("ff", 16);
        result8 = Integer.signum(-5);
        result9 = Double.max(1, 2.5);
        long elapsed = System.nanoTime() - start;
        result10 = 1;
        if (!Boolean.parseBoolean("yes")) {
            result10 = 2;
        }
    }
}
