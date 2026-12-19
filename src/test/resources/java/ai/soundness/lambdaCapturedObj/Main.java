public class Main {
    public static void main(String[] args) {
        B b=new B();
        Runnable r=()->b.v=6;
        r.run();
        if(b.v==6){
            System.out.println("MARK1");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
