public class Main {
    static int n;
    static synchronized void f(){
        n=1;
    }
    public static void main(String[] args) {
        f();
        if(n==1){
            System.out.println("MARK1");
        }
    }
}
