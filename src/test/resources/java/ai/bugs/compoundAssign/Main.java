public class Main {
    static int result;
    static int result2;
    static int result3;
    static int result4;
    static int result5;
    static int result6;

    public static void main(String[] args) {
        int x = 3;
        x *= 2;
        int y = 20;
        y /= 4;
        int z = 17;
        z %= 5;
        int w = 1;
        w <<= 3;
        int[] a = {1, 2};
        a[0] += 5;
        a[1] *= 3;
        result = x;
        result2 = y;
        result3 = z;
        result4 = w;
        result5 = a[0];
        result6 = a[1];
        if (x == 6) {
            System.out.println("six");
        }
        if (a[0] == 6) {
            System.out.println("six");
        }
    }
}
