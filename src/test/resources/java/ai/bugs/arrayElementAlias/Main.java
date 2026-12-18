public class Main {
    static int result;
    static int result2;

    public static void main(String[] args) {
        int[] a = {1, 1};
        a[1] = a[0];
        a[0]++;
        result = a[0];
        result2 = a[1];
        if (a[1] == 1) {
            System.out.println("still one");
        }
    }
}
