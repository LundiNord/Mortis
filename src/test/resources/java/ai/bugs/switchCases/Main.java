public class Main {
    static int result;
    static int result2;
    static int result3;
    static String result4;

    public static void main(String[] args) {
        int x = 100;
        int z = 500;
        switch (x + x) {
            case 100 -> {
                z++;
            }
            case 200 -> {
                z += 2;
            }
            default -> {
                z--;
            }
        }
        result = z;                 // the case was compared with itself: all cases ran, z unknown
        int unknown = args.length;
        int w = 0;
        switch (unknown) {
            case 1 -> {
                w = 1;
            }
            default -> {
                w = 2;
            }
        }
        result2 = w;
        int k = 3;
        int v = 0;
        switch (k) {
            case 1 -> {
                v = 10;
            }
            case 2 -> {
                v = 20;
            }
        }
        result3 = v;                // no label matches and there is no default
        String s = "b";
        result4 = "none";
        switch (s) {
            case "a" -> {
                result4 = "A";
            }
            case "b" -> {
                result4 = "B";
            }
            default -> {
                result4 = "?";
            }
        }
    }
}
