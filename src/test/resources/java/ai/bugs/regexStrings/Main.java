public class Main {
    static String result;
    static boolean result2;
    static boolean result3;
    static int result4;
    static boolean result5;
    static boolean result6;
    static String result7;
    static int result8;

    public static void main(String[] args) {
        String a = "ab";
        String b = "b";
        if (args.length > 0) {
            a = "b";
        }
        result = b;                             // merging mutated b through shared items
        String c = "xab";
        if (args.length > 1) {
            c = "ab";
        }
        // c is [x?] a b in a position model: "ab" may be the value
        result2 = c.startsWith("ab");           // was false
        result3 = c.equals("ab");               // was false
        result4 = "hello".indexOf('l');         // returned a boolean
        result5 = a.isEmpty();
        result6 = c.contains("q");
        result7 = "x" + 1 + 'y';                // + a char went missing
        result8 = Integer.parseInt("42");       // parsed "[4, 2]"
    }
}
