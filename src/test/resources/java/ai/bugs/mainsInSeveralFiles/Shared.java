public class Shared {
    static void print(int caller) {
        if (caller == 1) {
            System.out.println("first");
        }
        if (caller == 2) {
            System.out.println("second");
        }
        if (caller == 3) {
            System.out.println("nobody");
        }
    }
}
