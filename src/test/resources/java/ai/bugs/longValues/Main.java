public class Main {
    static long result;
    static long result2;
    static int result3;
    static long result4;
    static long result5;
    static long result6;
    static long result7;
    static String result8;
    static long result9;
    static int result10;
    static int result11;

    public static void main(String[] args) {
        long big = 3000000000L;
        result = big + big;
        long l2 = 2147483647;
        l2 = l2 + 1;
        result2 = l2;
        result3 = (int) big;
        long max = 9223372036854775807L;
        max++;
        result4 = max;
        long five = 5;
        result5 = five * 1000000000;
        int x = 2147483647;
        result6 = x + 1;
        result7 = x + 1L;
        result8 = "v" + big;
        result9 = Math.round(2.5);
        short s = 32767;
        s++;
        result10 = s;
        byte b = 127;
        b += 1;
        result11 = b;
        if (l2 > 2147483647L) {
            System.out.println("no int overflow for long");
        }
        if (result6 < 0) {
            System.out.println("int overflow wraps");
        }
    }
}
