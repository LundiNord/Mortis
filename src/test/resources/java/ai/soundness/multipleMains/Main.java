public class Main {
    static int calls = 0;

    public static void main(String[] args) {
        System.out.println("MARK1");
        Shared.print(1);
        calls++;
        if (calls > 1) {
            System.out.println("MARK2");
        }
    }
}

class Other {
    public static void main(String args[]) {
        System.out.println("MARK3");
        Shared.print(2);
        if (Main.calls == 0) {
            System.out.println("MARK4");
        }
    }

    static class Nested {
        public static void main(String... args) {
            System.out.println("MARK5");
            Shared.print(3);
        }
    }
}

class Shared {
    static void print(int caller) {
        if (caller == 1) {
            System.out.println("MARK6");
        } else if (caller == 2) {
            System.out.println("MARK7");
        } else if (caller == 3) {
            System.out.println("MARK8");
        } else {
            System.out.println("MARK9");
        }
    }

    static int main(int notAnEntryPoint) {
        return notAnEntryPoint + 1;
    }
}
