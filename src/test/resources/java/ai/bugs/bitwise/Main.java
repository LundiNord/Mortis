public class Main {
    static int result;
    static int result2;
    static int result3;
    static int result4;
    static int result5;
    static boolean result6;

    public static void main(String[] args) {
        int x = 6;
        result = x & 3;
        result2 = x | 1;
        result3 = -8 >>> 28;
        result4 = ~x;
        result5 = x ^ 5;
        boolean a = true;
        result6 = a ^ true;
        int y = args.length;
        if ((y & 1) == 0) {
            System.out.println("even");
        }
    }
}
