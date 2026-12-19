public class Main {
    static void f(B b){
        b.v=1;
        b=new B();
        b.v=2;
    }
    public static void main(String[] args) {
        B b=new B();
        f(b);
        if(b.v==1){
            System.out.println("MARK1");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
