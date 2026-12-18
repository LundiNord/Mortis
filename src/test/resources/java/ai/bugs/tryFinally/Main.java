import java.util.Scanner;

public class Main {
    static int result;
    static int result2;

    public static void main(String[] args) {
        int x = 1;
        try {
            x = 1;
        } finally {
            x = 2;
        }
        result = x;
        try (Scanner in = new Scanner(System.in)) {
            x = 5;
        }
        result2 = x;
    }
}
