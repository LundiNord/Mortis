public class Main {
    static int result;
    static int result2;
    static int result3;
    static char result4;
    static int result5;

    public static void main(String[] args) {
        char space = ' ';
        int d = space - '0';
        char five = '5';
        int digit = five - '0';
        char c = 'a';
        int sum = 'a' + 'b';
        char next = 'a';
        next++;
        int count = 0;
        for (char l = 'a'; l <= 'c'; l++) {
            count = count + 1;
        }
        result = d;
        result2 = digit;
        result3 = sum;
        result4 = next;
        result5 = count;
        if (d < 0) {
            System.out.println("negative");
        }
        if (digit == 5) {
            System.out.println("five");
        }
        if (c == 97) {
            System.out.println("a");
        }
    }
}
