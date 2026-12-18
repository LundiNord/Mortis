public class Main {
    static int x = 5;
    static int result;
    static int result2;
    static int result3;

    static int readField() {
        return x;
    }

    static int localShadowsField() {
        int x = 1;
        return x;
    }

    static void writeField() {
        x = 6;
    }

    public static void main(String[] args) {
        int x = 0;
        result = readField();
        result2 = localShadowsField();
        writeField();
        result3 = x;
        if (readField() == 6) {
            System.out.println("field written");
        }
    }
}
