public class Main {
    static int n;
    static void hit(){
        n=1;
    }
    public static void main(String[] args) {
        Runnable r=Main::hit;
        r.run();
        if(n==1){
            System.out.println("MARK1");
        }
    }
}
