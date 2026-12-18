public class Main {
    static boolean result;
    static boolean result2;
    static int result3;

    public static void main(String[] args) {
        int n = 3;
        boolean c;
        c = n > 0 && n < 5;
        boolean d = n > 5 || n == 3;
        result = c;
        result2 = d;
        int x = 0;
        if (n > 0 && n < 5) {
            x = 1;
        }
        result3 = x;
    }
}
