package app;

public class Main {
    public static void main(String[] args) {
        System.out.println("MARK1");
        Shared.print(true);
    }
}

class Other {
    public static void main(String[] args) {
        System.out.println("MARK2");
        Shared.print(false);
    }
}

class Shared {
    static void print(boolean first) {
        if (first) {
            System.out.println("MARK3");
        } else {
            System.out.println("MARK4");
        }
    }
}
