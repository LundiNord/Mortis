public class Main {
    static int result;
    static int result2;
    static int result3;
    static int result4;

    static int f(int a) {
        if (a > 0) {
            return 1;
        } else {
            a = a + 1;
        }
        if (a > 5) {
            return 2;
        } else {
            a = a + 2;
        }
        result2 = a;
        return 3;
    }

    static int g(int a) {
        if (a > 0) {
            return 10;
        }
        return a;
    }

    static int h(int a) {
        if (a > 0) {
            return 4;
        } else {
            return 5;
        }
    }

    public static void main(String[] args) {
        result = f(args.length);
        result3 = g(-1);
        result4 = h(args.length);
    }
}
