public class Main {
    static int result;
    static int result2;
    static int result3;
    static int result4;
    static int result5;
    static int[] arr = new int[3];
    static int counter;

    static void bump() {
        counter = counter + 1;
    }

    public static void main(String[] args) {
        result = 7;
        int untouched = 3;
        boolean[] seen = new boolean[5];
        for (int i = 0; i < args.length; i++) {
            if (!seen[i]) {             // an if in a loop made every variable and field unknown
                seen[i] = true;
            }
        }
        result2 = untouched;
        // writes inside loops must still be forgotten
        result3 = 1;
        for (int i = 0; i < args.length; i++) {
            if (i > 2) {
                result3 = 2;
            }
        }
        for (int i = 0; i < args.length; i++) {
            arr[0] = 9;
        }
        result4 = arr[0];
        counter = 0;
        for (int i = 0; i < args.length; i++) {
            bump();
        }
        result5 = counter;
    }
}
