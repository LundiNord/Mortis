public class Main {
    static String result;
    static int result2;
    static int result3;
    static int result4;

    public static void main(String[] args) {
        String s = "a";
        if (args.length > 0) {
            s = "b";
        }
        result = s;
        int[] a = {1};
        if (args.length > 0) {
            a[0] = 2;
        }
        result2 = a[0];
        int[] b = {7};
        int[] alias = b;
        if (args.length > 1) {
            System.out.println("branch");
        }
        alias[0] = 8;
        result3 = b[0];
        String same = "c";
        if (args.length > 2) {
            same = "c";
        }
        result4 = same.length();
        if (s.equals("b")) {
            System.out.println("b");
        }
        if (a[0] == 2) {
            System.out.println("two");
        }
    }
}
