public class Main {
    static int result;
    static int result2;
    static int result3;
    static int result4;
    static int result5;
    static int result6;

    static int check(int n) {
        if (n > 2) {
            throw new IllegalArgumentException();
        }
        return n;
    }

    public static void main(String[] args) {
        int x = 0;
        try {
            x = Integer.parseInt(args[0]);
            x = 5;
        } catch (NumberFormatException e) {
            x = -1;
        }
        if (x == -1) {
            result = 1;
        }
        int y = 0;
        try {
            y = 7;
        } catch (RuntimeException e) {
            y = -1;
        }
        result2 = y;
        int z = 0;
        try {
            z = check(args.length);
        } catch (IllegalArgumentException e) {
            z = 9;
        }
        if (z == 9) {
            result3 = 1;
        }
        int[] a = new int[2];
        int w = 0;
        try {
            a[args.length] = 1;
            w = 1;
        } catch (ArrayIndexOutOfBoundsException e) {
            w = 2;
        }
        if (w == 2) {
            result4 = 1;
        }
        int d = 0;
        try {
            d = 10 / args.length;
            d = 1;
        } catch (ArithmeticException e) {
            d = 3;
        }
        if (d == 3) {
            result5 = 1;
        }
        result6 = parse(args);
    }

    static int parse(String[] args) {
        try {
            return Integer.parseInt(args[0]);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
