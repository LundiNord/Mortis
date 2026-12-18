public class Main {
    static int result;

    public static void main(String[] args) {
        Child child = new Child(5);
        result = child.seen;
    }
}

class Parent {
    int base;

    Parent(int x) {
        base = x;
    }
}

class Child extends Parent {
    int seen;

    Child(int x) {
        super(x + 1);
        seen = x;
    }
}
