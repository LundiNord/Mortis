public class Main {
    static double result;
    static double result2;
    static int result3;
    static int result4;
    static double result5;
    static int result6;
    static double result7;
    static int result8;

    public static void main(String[] args) {
        int i = 3;
        double d = i + 0.5;
        double e = 7;
        double h = e / 2;
        int t = (int) 3.7;
        int big = 2147483647;
        int over = big + 1;
        double p = Math.pow(2, 0.5);
        long l = 5L;
        double m = 1.5;
        if (args.length > 0) {
            m = 0;
        }
        int q = 7 / 2;
        result = d;
        result2 = h;
        result3 = t;
        result4 = over;
        result5 = p;
        result6 = (int) l;
        result7 = m;
        result8 = q;
        if (d == 3.5) {
            System.out.println("3.5");
        }
        if (t == 3) {
            System.out.println("3");
        }
        if (over < 0) {
            System.out.println("wrapped");
        }
    }
}
