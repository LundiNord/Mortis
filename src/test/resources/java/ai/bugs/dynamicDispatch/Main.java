public class Main {
    static int result;
    static int result2;

    public static void main(String[] args) {
        Shape s = new Sq();
        result = s.sides();
        if (s.sides() == 0) {
            System.out.println("dead: Sq overrides sides");
        }
        Animal dog = new Dog();
        result2 = dog.twice();
    }
}

interface Shape {
    default int sides() {
        return 0;
    }
}

class Sq implements Shape {
    public int sides() {
        return 4;
    }
}

class Animal {
    int legs() {
        return 2;
    }

    int twice() {
        return legs() * 2;
    }
}

class Dog extends Animal {
    int legs() {
        return 4;
    }
}
