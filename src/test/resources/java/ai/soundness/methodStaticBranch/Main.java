public class Main {
    static int count = 1;

    static void check(boolean reset) {
        if (reset) {
            count = 0;
        }
        if (count == 1) {
            System.out.println("MARK1");
        }
    }

    public static void main(String[] args) {
        check(args.length > 1);
    }
}
