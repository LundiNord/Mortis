public class Main {
    static int result;
    static boolean result2;
    static String result3;
    static boolean result4;
    static char result5;
    static String result6;
    static boolean result7;

    public static void main(String[] args) {
        String s = "abc";
        result = s.length();
        result2 = s.equals("abd");
        result3 = s + 1;                        // exact value was lost
        String t = "xyz";
        if (args.length > 0) {
            t = "xy";
        }
        result4 = t.contains("q");              // q is never contained
        result5 = s.toUpperCase().charAt(1);    // toUpperCase and charAt lost the exact value
        result6 = s + true;                     // VoidValue
        result7 = t == "abc";                   // VoidValue
    }
}
