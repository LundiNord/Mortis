public class Main {
    static boolean result;
    static boolean result2;
    static boolean result3;
    static String result4;
    static double result5;
    static long result6;
    static int result7;
    static boolean result8;
    static boolean result9;
    static int result10;
    static boolean result11;
    static boolean result12;

    public static void main(String[] args) {
        int x = 0;
        int y = Integer.MAX_VALUE - 1;
        int z = 1;
        if (args.length > 0) {
            x = 5;
            y = Integer.MAX_VALUE;
            z = 3;
        }
        // x in {0, 5}, y in {MAX - 1, MAX}, z in {1, 3}
        result = x >= 10;                       // biggerEqual was inverted: true
        result2 = x >= 0;
        result3 = x % 3 < 3;                    // % was not supported
        result4 = "v" + x;                      // string concatenation returned an int
        int two = 2;
        result5 = two + 0.5;                    // the double was truncated to int
        result6 = two + 10000000000L;           // ClassCastException
        result7 = Integer.MAX_VALUE + two - 1;  // saturated instead of wrapping
        result8 = y + 1 > 0;                    // saturated: true, but MAX + 1 wraps to MIN
        result9 = x == 7;
        result10 = two & 3;                     // bitwise operators were not supported
        result11 = x == z;                      // {0, 5} == {1, 3}: different sizes were "false"; no overlap: false
        result12 = x * 2 + 1 != 4;              // odd numbers are never 4
    }
}
