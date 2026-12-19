public class Main {
    public static void main() {
        while (true) {
            System.out.println("MARK1");
        }
    }

    public static void main(String[] args) {
        System.out.println("MARK2");
        if (args.length > 0) {
            System.out.println("MARK3");
        }
        onlyCalledHere();
    }

    static void onlyCalledHere() {
        System.out.println("MARK4");
    }
}
