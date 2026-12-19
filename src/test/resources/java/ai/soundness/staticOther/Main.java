public class Main {
    public static void main(String[] args) {
        C.inc();
        C.inc();
        if(C.n==2){
            System.out.println("MARK1");
        }
        if(C.n==0){
            System.out.println("MARK2");
        }
    }
}
class C{static int n; static void inc(){n++;}}
