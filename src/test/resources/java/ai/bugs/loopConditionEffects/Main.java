public class Main {
    static int result;
    static int result2;
    static int result3;

    public static void main(String[] args) {
        int i = 0;
        while (i++ < args.length) {
            result = 2;
        }
        if (i == 2) {
            result = 1;
        }
        int s = 0;
        for (int a = 0, b = 10; a < b; a++, b--) {
            s++;
        }
        result2 = s;
        int n = 10;
        int k = 0;
        while (k < n) {
            k++;
        }
        result3 = n;
    }
}
