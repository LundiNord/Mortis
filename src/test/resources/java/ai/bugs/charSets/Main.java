public class Main {
    static boolean result;
    static boolean result2;
    static int result3;
    static boolean result4;
    static char result5;
    static boolean result6;
    static String result7;

    public static void main(String[] args) {
        char c = 'a';
        char d = 'a';
        if (args.length > 0) {
            c = 'b';
            d = 'c';
        }
        // c in {a, b}, d in {a, c}
        result = c == 'x';                  // disjoint: false
        result2 = c == 'a';                 // {a, b} == {a}: was false, but may be true
        result3 = 'a' + 'b';                // char + char is an int: 195
        result4 = c < 'z';                  // comparisons were not supported
        char e = 'y';
        e++;
        result5 = e;                        // ++ was not supported
        char f = c;
        f = 'q';
        result6 = c == 'q';                 // copies shared their set
        result7 = "" + 'k';
    }
}
