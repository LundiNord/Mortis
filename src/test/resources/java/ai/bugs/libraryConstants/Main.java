public class Main {
    static int result;
    static long result2;
    static double result3;
    static boolean result4;
    static boolean result5;
    static char result6;
    static long result7;
    static double result8;
    static int result9;

    public static void main(String[] args) {
        result = Integer.MAX_VALUE;                 // was unknown
        result2 = Long.MIN_VALUE;                   // was unknown
        result3 = Math.PI;                          // was unknown
        result4 = Character.isDigit('5');           // ClassCastException
        result5 = Character.isLetter('5');
        result6 = Character.toUpperCase('a');
        result7 = Long.parseLong("12345678901");
        result8 = Double.POSITIVE_INFINITY;
        Integer boxed = 7;
        result9 = boxed.intValue() + Character.getNumericValue('3');
    }
}
