public class Main {
    static int result;

    static int count(int limit) {
        int x = 0;
        do {
            x++;
            if (x > limit) {
                return x;
            }
        } while (true);
    }

    public static void main(String[] args) {
        result = count(args.length);
        if (result > 0) {
            System.out.println("at least one iteration");
        }
    }
}
