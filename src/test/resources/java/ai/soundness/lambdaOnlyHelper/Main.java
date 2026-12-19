public class Main {
    static void helper(){
        System.out.println("MARK1");
    }
    public static void main(String[] args) {
        Runnable r=()->helper();
        r.run();
    }
}
