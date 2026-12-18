public class Main {
    static String result;
    static String result2;
    static String result3;
    static String result4;
    static String result5;
    static String result6;

    public static void main(String[] args) {
        result = "x" + 5;
        result2 = 5 + "x";
        result3 = "a" + 'b';
        result4 = true + "x";
        result5 = Integer.toString(5);
        result6 = "v" + 1.5;
        if (result.equals("x5")) {
            System.out.println("ok");
        }
        if (result4.equals("truex")) {
            System.out.println("ok");
        }
    }
}
