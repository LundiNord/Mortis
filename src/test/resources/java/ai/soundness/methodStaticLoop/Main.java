import java.util.Scanner;

public class Main {
    static int count;

    static void read(Scanner in) {
        count = 0;
        for (int i = 0; i < 3; i++) {
            if (count == 1) {
                System.out.println("MARK1");
            }
            count++;
            in.hasNext();
        }
    }

    public static void main(String[] args) {
        read(new Scanner(System.in));
    }
}
