public class Main {
    public static void main(String[] args) {
        B b=new B();
        Runnable r=()->b.inc();
        r.run();
        if(b.v==1){
            System.out.println("MARK1");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
