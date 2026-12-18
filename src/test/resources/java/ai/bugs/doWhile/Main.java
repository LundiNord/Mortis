public class Main {
    static int result;
    static int result2;
    static int result3;
    static int flag;

    static void init(int n) {
        int i = 0;
        do {
            i++;
        } while (i < n);
        flag = 1;
    }

    public static void main(String[] args) {
        init(args.length);
        if (flag == 1) {
            result = 1;
        }
        int x = 0;
        do {
            x = 5;
        } while (false);
        result2 = x;
        int c = 0;
        do c++; while (c < args.length);
        if (c > 0) {
            result3 = 1;
        }
    }
}
