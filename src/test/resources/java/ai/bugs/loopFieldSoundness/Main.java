public class Main {
    static int result;
    static int result2;
    static int result3;
    static int result4;
    static int result5;
    static Point pt = new Point();
    static int a;
    static int b;
    static int c;
    static int d;

    static void work(int n) {
        for (int i = 0; i < n; i++) {
            d = 4;
        }
    }

    public static void main(String[] args) {
        Point q = pt;
        for (int i = 0; i < args.length; i++) {
            q.x = 5;
        }
        result = pt.x;
        a = 1;
        for (int i = 0; i < args.length; i++) {
            for (int j = 0; j < args.length; j++) {
                a = 2;
            }
        }
        result2 = a;
        b = 1;
        int k = 0;
        while (k < args.length) {
            b = 2;
            k++;
        }
        result3 = b;
        c = 1;
        for (String s : args) {
            c = 2;
        }
        result4 = c;
        d = 1;
        work(args.length);
        result5 = d;
    }
}

class Point {
    int x;
}
