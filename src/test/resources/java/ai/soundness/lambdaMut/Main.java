public class Main {
    static int n;
    public static void main(String[] args) {
        Runnable r=()->{n=5;};
        r.run();
        if(n==5){
            System.out.println("MARK1");
        }
    }
}
