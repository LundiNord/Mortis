public class Main {
    static int result;
    static int result2;

    public static void main(String[] args) {
        int a = args.length;
        int x = 0;
        if (a > 0) {
            if (a > 5) {
                x = 1;
            } else {
                x = 1;
            }
        }
        result = x;
        int y = 0;
        if (a > 1) {
            if (a > 2) {
                y = 2;
            }
            y = y + 10;
        } else {
            y = 5;
        }
        result2 = y;
        if (x == 0) {
            System.out.println("zero");
        }
        if (y == 5) {
            System.out.println("five");
        }
    }
}
