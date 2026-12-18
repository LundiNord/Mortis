public class Main {
    static int result;
    static int result2;
    static int result3;

    static int count(int... values) {
        return values.length;
    }

    static int first(String label, int... values) {
        return values[0];
    }

    public static void main(String[] args) {
        result = count(1, 2, 3);
        result2 = first("a", 7, 8);
        result3 = count();
    }
}
