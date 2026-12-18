public class Main {
    static int result;
    static int result2;
    static int result3;
    static final int K;

    static {
        K = 7;
    }

    static int pick(int n) {
        if (n > 5) {
            return 1;
        }
        return switch (n) {
            case 1 -> 10;
            default -> 20;
        };
    }

    public static void main(String[] args) {
        String s = "x";
        s.length();
        int r = switch (args.length) {
            case 1 -> 10;
            default -> 20;
        };
        result = r;
        if (r == 20) {
            System.out.println("possible");
        }
        int x = 3;
        x = switch (args.length) {
            case 1 -> 30;
            default -> 40;
        };
        result2 = x;
        result3 = pick(args.length);
        if (result3 == 20) {
            System.out.println("possible");
        }
    }
}
