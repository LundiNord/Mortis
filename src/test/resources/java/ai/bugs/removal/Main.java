public class Main {
    static int result;
    static int result2;

    static int g(int a) {
        if (a == 1) {
            return 10;
        }
        return 20;
    }

    public static void main(String[] args) {
        result = g(1);
        result = result + g(2);
        int i = 0;
        if (i++ > 5) {
            result2 = -1;
        }
        int j = 0;
        if (j > 5) {
            result2 = -2;
        }
        while (j > 5) {
            j--;
        }
        result2 = i;
    }
}
