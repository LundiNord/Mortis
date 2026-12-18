public class Main {
    static int result;

    static int f(int a) {
        if (a == 1) {
            return 10;
        }
        return 20;
    }

    public static void main(String[] args) {
        result = f(1) + f(2);
    }
}
