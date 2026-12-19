public class Main {
    public static void main(String[] args) {
        B a=new B();
        B c=new B();
        B b=a;
        b=c;
        b.v=4;
        if(c.v==4){
            System.out.println("MARK1");
        }
        if(a.v==0){
            System.out.println("MARK2");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
