public class Main {
    static boolean result;
    static boolean result2;
    static boolean result3;
    static long result4;
    static int result5;

    public static void main(String[] args) {
        long m = 0;
        if (args.length > 3) {
            m = 7;
        }
        long big = m * 1_000_000_000_000L;
        result = big >= 0;
        if (big > 8_000_000_000_000L) {
            result4 = -1;
        }
        long w = Long.MAX_VALUE - m;
        w = w + 8;
        result2 = w < 0;
        long p = Long.MAX_VALUE - 1 - m;
        result3 = p < Long.MAX_VALUE;
        long r = (m + 10) % 4;
        if (r > 3) {
            result4 = -2;
        }
        int small = (int) m;
        if (small > 7) {
            result4 = -3;
        }
        long n = args.length;
        long doubled = n * 2;
        if (doubled < -5_000_000_000L) {
            result4 = -4;
        }
        int truncated = (int) (m + 4_294_967_296L);
        result5 = truncated;
    }
}
