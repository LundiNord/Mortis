public class Main {
    static int result;
    static double result2;
    static double result3;
    static double result4;
    static double result5;

    public static void main(String[] args) {
        double half = 2.5;
        result = (int) Math.round(half);
        result2 = Math.max(half, 1.0);
        result3 = Math.sin(0.0);
        double dd = 2.0;
        dd--;
        result4 = dd;
        float f = 1.5f;
        result5 = f;
    }
}
