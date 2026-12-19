public class Main {
    static int n;
    public static void main(String[] args) {
        Runnable r=()->{
            if(n==3){
                System.out.println("MARK1");
            }
        };
        n=3;
        r.run();
    }
}
