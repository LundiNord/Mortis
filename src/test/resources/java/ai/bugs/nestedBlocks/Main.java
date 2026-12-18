public class Main {
    static int result;
    static int result2;

    public static void main(String[] args) {
        int x = 0;
        {
            x = 3;
        }
        result = x;
        synchronized (args) {
            x = 4;
        }
        result2 = x;
    }
}
