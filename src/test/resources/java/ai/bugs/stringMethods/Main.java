public class Main {
    static boolean result;
    static boolean result2;
    static int result3;
    static String result4;
    static String result5;
    static int result6;
    static boolean result7;
    static String result8;
    static String result9;
    static int result10;
    static boolean result11;

    public static void main(String[] args) {
        String s = "abc";
        result = s.equals("a.c");                 // was a regex match: true
        result2 = "(".equals("(");                // was PatternSyntaxException
        result3 = s.indexOf('b');                 // was ClassCastException
        result4 = s.replace('a', 'x');            // was ClassCastException
        result5 = String.valueOf(42);
        result6 = s.lastIndexOf("c");
        result7 = s.contentEquals("abc");         // was misspelled: unknown
        result8 = s.repeat(args.length);          // unknown count: was ClassCastException
        result9 = s.concat("d");
        result10 = Integer.parseInt("12");
        result11 = s.equals(null);
    }
}
