public class Main {
    static int result;
    static int result2;
    static int result3;
    static int k;

    static {
        k = 7;
    }

    static {
        late = 2;
    }

    static int late = 1;

    public static void main(String[] args) {
        if (k == 7) {
            result = 1;
        }
        Box box = new Box();
        if (box.v == 3) {
            result2 = 1;
        }
        result3 = late;
    }
}

class Box {
    int v;

    {
        v = 3;
    }
}
