public class Main {
    static int result;
    static int result2;
    static int result3;
    static int result4;
    static int result5;
    static int result6;

    public static void main(String[] args) {
        int x = 5;
        int negated = -x;
        result = x;
        result2 = negated;
        int a = 0;
        int b = a;
        a++;
        result3 = b;
        result4 = a;
        int c = 7;
        int post = c++;
        int pre = ++c;
        result5 = post;
        result6 = pre;
        if (b == 0) {
            System.out.println("b unchanged");
        }
    }
}
