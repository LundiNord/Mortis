public class Main {
    static int result;
    static int result2;
    static int result3;
    static boolean result4;

    public static void main(String[] args) {
        boolean[] composite = new boolean[1_000_001];
        result = composite.length;          // elements are not tracked, the length is
        if (args.length > 0) {
            composite[4] = true;
        }
        result3 = 0;
        if (composite.length != 1_000_001) {
            result3 = -1;                   // dead
        }
        result4 = composite[5];             // not tracked: unknown, not false
        for (int i = 2; i * i <= 1_000_000; i++) {
            if (!composite[i]) {
                for (int j = i * i; j <= 1_000_000; j += i) {
                    composite[j] = true;
                }
            }
        }
        result2 = 0;
        if (composite[7]) {
            result2 = 1;
        }
    }
}
